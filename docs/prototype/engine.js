/**
 * 轻塑 FitCraft — 核心算法与练吃一体化把关引擎 (v2.0)
 * 支持按周内每一天动态同步训练课表与饮食目标、7日周计划装配、综合安全把关
 */

const FitEngine = (() => {
  function getDeps(injected) {
    if (injected) return injected;
    return {
      WORKOUT_LIBRARY: typeof WORKOUT_LIBRARY !== 'undefined' ? WORKOUT_LIBRARY : {},
      DIET_STRATEGIES: typeof DIET_STRATEGIES !== 'undefined' ? DIET_STRATEGIES : {},
      DAILY_MEAL_TEMPLATES: typeof DAILY_MEAL_TEMPLATES !== 'undefined' ? DAILY_MEAL_TEMPLATES : {},
      BUILTIN_PLANS: typeof BUILTIN_PLANS !== 'undefined' ? BUILTIN_PLANS : []
    };
  }

  // 1. 基础生理代谢计算
  function calcBaseMetabolism(profile) {
    const { gender, age, height, weight, waist, hip, activity } = profile;
    const heightM = height / 100;
    const bmi = +(weight / (heightM * heightM)).toFixed(1);

    let bmiStatus = '标准';
    let bmiColor = '#0D9488';
    if (bmi < 18.5) { bmiStatus = '偏瘦'; bmiColor = '#4F46E5'; }
    else if (bmi < 24.0) { bmiStatus = '标准'; bmiColor = '#0D9488'; }
    else if (bmi < 28.0) { bmiStatus = '轻度超重'; bmiColor = '#D97706'; }
    else { bmiStatus = '大基数'; bmiColor = '#DC2626'; }

    const rawBmr = gender === 'male'
      ? (10 * weight + 6.25 * height - 5 * age + 5)
      : (10 * weight + 6.25 * height - 5 * age - 161);
    const bmr = Math.round(rawBmr);
    const tdee = Math.round(bmr * (activity || 1.375));
    const whr = hip > 0 ? +(waist / hip).toFixed(2) : 0;
    const whrRisk = (gender === 'male' ? whr >= 0.90 : whr >= 0.85) ? '偏高' : '正常';
    const idealMin = +(19.5 * heightM * heightM).toFixed(1);
    const idealMax = +(23.5 * heightM * heightM).toFixed(1);
    const absFloor = gender === 'male' ? 1500 : 1200;
    const safeMinKcal = Math.max(bmr, absFloor);
    const targetWaterMl = Math.round(weight * 33);

    return { bmi, bmiStatus, bmiColor, bmr, tdee, whr, whrRisk, idealMin, idealMax, safeMinKcal, targetWaterMl };
  }

  // 2. 按「方案 + 周内具体某一天」计算当日练与吃目标
  function calcDayTargets(profile, plan, dayIdx = 0, readiness = 'normal', workoutDone = false, deps) {
    const { WORKOUT_LIBRARY: WL, DIET_STRATEGIES: DS } = getDeps(deps);
    const base = calcBaseMetabolism(profile);
    const workoutType = (plan && plan.schedule && plan.schedule[dayIdx]) ? plan.schedule[dayIdx] : 'rest';
    const workout = WL[workoutType] || { id: 'rest', label: '完全休息', durationMin: 0, kcal: 0, exercises: [] };
    const isTrainingDay = workoutType !== 'rest' && workoutType !== 'stretch';

    const stratKey = (plan && plan.dietStrategy) || 'balanced';
    const strat = DS[stratKey] || DS.balanced || { name: '均衡控卡', trainDeficitDelta: 0, restDeficitDelta: 60, carbRatioTrain: 0.44, carbRatioRest: 0.40 };

    const baseDeficit = plan ? (plan.deficit || 0) : 350;
    let dayDeficit = baseDeficit + (isTrainingDay ? strat.trainDeficitDelta : strat.restDeficitDelta);

    // 当日饮食模式标签
    let dayDietTag = isTrainingDay ? '训练日 · 均衡供能' : '休息日 · 温和控卡';
    if (stratKey === 'carb_cycle') {
      dayDietTag = isTrainingDay ? '训练日 · 中高碳供能' : '休息日 · 低碳燃脂';
    } else if (stratKey === 'if_168') {
      dayDietTag = isTrainingDay ? '训练日 · 16+8窗口' : '休息日 · 16+8控卡';
    } else if (stratKey === 'lean_surplus') {
      dayDietTag = isTrainingDay ? '训练日 · 干净盈余' : '休息日 · 热量维持';
    }

    // 状态自适应仅作用于启用时（例如今日切疲惫/生理期）
    let readinessNote = '';
    if (readiness === 'period') {
      dayDeficit = Math.min(dayDeficit, 100);
      readinessNote = '生理期模式：已回调热量缺口，训练建议改为温和拉伸。';
    } else if (readiness === 'tired') {
      dayDeficit = Math.min(dayDeficit, 150);
      readinessNote = '疲惫恢复模式：已适度放宽碳水预算，避免高强度训练。';
    }

    if (base.bmi < 18.5 && dayDeficit > 0) {
      dayDeficit = 0;
      readinessNote = 'BMI 偏低，系统护栏已取消热量缺口。';
    }

    const extraBurn = workoutDone ? workout.kcal : 0;
    let targetKcal = Math.round(base.tdee - dayDeficit + Math.round(extraBurn * 0.45));
    if (targetKcal < base.safeMinKcal) targetKcal = base.safeMinKcal;

    const goal = plan ? plan.goal : 'fat_loss';
    const proteinPerKg = goal === 'muscle_gain' ? 1.8 : (base.bmi >= 28 ? 1.45 : 1.65);
    const targetProtein = Math.round(profile.weight * proteinPerKg);

    const carbRatio = isTrainingDay ? strat.carbRatioTrain : strat.carbRatioRest;
    let targetCarbs = Math.round((targetKcal * carbRatio) / 4);
    let targetFat = Math.round((targetKcal - targetProtein * 4 - targetCarbs * 4) / 9);
    const minFat = Math.max(36, Math.round(profile.weight * 0.65));
    if (targetFat < minFat) {
      targetFat = minFat;
      targetCarbs = Math.max(70, Math.round((targetKcal - targetProtein * 4 - targetFat * 9) / 4));
    }

    const targetFiber = profile.gender === 'male' ? 28 : 25;

    return {
      ...base,
      dayIdx,
      workoutType,
      workout,
      isTrainingDay,
      dietStrategyName: strat.name,
      dayDietTag,
      dayDeficit,
      extraBurn,
      targetKcal,
      targetProtein,
      targetCarbs,
      targetFat,
      targetFiber,
      readinessNote
    };
  }

  // 3. 根据当前方案与个人体量，自动生成 7 天不重样的可执行餐单
  function buildWeekMealsForPlan(plan, profile, foodMap, deps) {
    const { DAILY_MEAL_TEMPLATES: TPL } = getDeps(deps);
    const trainTemplates = ['train_a', 'train_b', 'train_c'];
    const restTemplates = ['rest_a', 'rest_b'];
    const weekMeals = [];

    for (let dayIdx = 0; dayIdx < 7; dayIdx++) {
      const t = calcDayTargets(profile, plan, dayIdx, 'normal', false, deps);
      let tplKey;
      if (plan.dietStrategy === 'if_168') {
        tplKey = 'if168_day';
      } else if (plan.goal === 'muscle_gain') {
        tplKey = t.isTrainingDay ? 'bulk_day' : 'train_b';
      } else {
        tplKey = t.isTrainingDay
          ? trainTemplates[dayIdx % trainTemplates.length]
          : restTemplates[dayIdx % restTemplates.length];
      }

      const raw = JSON.parse(JSON.stringify(TPL[tplKey] || TPL.train_a));

      // 按用户目标热量等比缩放默认克重，使大基数/小基数用户默认餐单都贴合自身预算
      let tplKcal = 0;
      Object.values(raw).flat().forEach(it => {
        const f = foodMap[it.foodId];
        if (f) tplKcal += (f.kcal * it.grams) / 100;
      });
      const scale = tplKcal > 0 ? Math.max(0.75, Math.min(1.45, t.targetKcal / tplKcal)) : 1;

      Object.keys(raw).forEach(slot => {
        raw[slot] = raw[slot].map(it => {
          const f = foodMap[it.foodId];
          if (!f || f.kcal < 15) return it; // 咖啡等零卡饮品不缩放
          const scaled = Math.round((it.grams * scale) / 10) * 10;
          return { foodId: it.foodId, grams: Math.max(10, Math.min(450, scaled)) };
        });
      });

      weekMeals.push(raw);
    }
    return weekMeals;
  }

  // 4. 计算单份食材营养
  function calcItemMacros(food, grams) {
    const ratio = grams / 100;
    return {
      kcal: Math.round(food.kcal * ratio),
      protein: +(food.protein * ratio).toFixed(1),
      carbs: +(food.carbs * ratio).toFixed(1),
      fat: +(food.fat * ratio).toFixed(1),
      fiber: +(food.fiber * ratio).toFixed(1),
      sodium: Math.round((food.sodium || 0) * ratio)
    };
  }

  // 5. 饮食成分计算 + 5维评分 + 精简把关引擎
  function evaluateDiet(meals, targets, foodMap) {
    const totals = { kcal: 0, protein: 0, carbs: 0, fat: 0, fiber: 0, sodium: 0 };
    const slotTotals = {};
    let highGiKcal = 0;
    let indulgeCount = 0;
    let totalItems = 0;
    const uniqueFoods = new Set();

    Object.entries(meals).forEach(([slotId, items]) => {
      const s = { kcal: 0, protein: 0, carbs: 0, fat: 0, fiber: 0, sodium: 0 };
      items.forEach(item => {
        const food = foodMap[item.foodId];
        if (!food) return;
        totalItems++;
        uniqueFoods.add(food.id);
        const m = calcItemMacros(food, item.grams);
        s.kcal += m.kcal;
        s.protein += m.protein;
        s.carbs += m.carbs;
        s.fat += m.fat;
        s.fiber += m.fiber;
        s.sodium += m.sodium;
        if (food.gi === 'high') highGiKcal += m.kcal;
        if (food.warningTag) indulgeCount++;
      });
      s.protein = +s.protein.toFixed(1);
      s.carbs = +s.carbs.toFixed(1);
      s.fat = +s.fat.toFixed(1);
      s.fiber = +s.fiber.toFixed(1);
      slotTotals[slotId] = s;

      totals.kcal += s.kcal;
      totals.protein += s.protein;
      totals.carbs += s.carbs;
      totals.fat += s.fat;
      totals.fiber += s.fiber;
      totals.sodium += s.sodium;
    });

    totals.protein = +totals.protein.toFixed(1);
    totals.carbs = +totals.carbs.toFixed(1);
    totals.fat = +totals.fat.toFixed(1);
    totals.fiber = +totals.fiber.toFixed(1);

    if (totalItems === 0) {
      return {
        totals, slotTotals, score: 0, grade: '-', gradeLabel: '待规划', gradeColor: '#94A3B8',
        statusDot: 'gray', uniqueCount: 0,
        dimensions: [
          { name: '热量', score: 0, max: 30 },
          { name: '蛋白', score: 0, max: 25 },
          { name: '碳脂', score: 0, max: 20 },
          { name: '纤维', score: 0, max: 15 },
          { name: '洁净', score: 0, max: 10 }
        ],
        alerts: [{ level: 'info', title: '该日尚未添加食材', detail: `推荐预算 ${targets.targetKcal} kcal，蛋白 ${targets.targetProtein}g` }]
      };
    }

    const kcalDiff = totals.kcal - targets.targetKcal;
    const absDiffRatio = Math.abs(kcalDiff) / Math.max(1, targets.targetKcal);
    let calScore = 30;
    if (totals.kcal < targets.safeMinKcal) {
      calScore = Math.max(4, Math.round(16 - ((targets.safeMinKcal - totals.kcal) / 50)));
    } else if (absDiffRatio <= 0.09) calScore = 30;
    else if (absDiffRatio <= 0.17) calScore = 24;
    else if (absDiffRatio <= 0.28) calScore = 15;
    else calScore = 8;

    const proteinRatio = totals.protein / Math.max(1, targets.targetProtein);
    let proteinScore = 25;
    if (proteinRatio >= 0.88 && proteinRatio <= 1.4) proteinScore = 25;
    else if (proteinRatio >= 0.72) proteinScore = 19;
    else if (proteinRatio >= 0.55) proteinScore = 12;
    else proteinScore = 6;

    let balanceScore = 20;
    const highGiRatio = totals.kcal > 0 ? highGiKcal / totals.kcal : 0;
    if (totals.fat < 30 || totals.fat > targets.targetFat * 1.45) balanceScore -= 6;
    if (totals.carbs < 55) balanceScore -= 7;
    if (highGiRatio > 0.25) balanceScore -= 6;
    else if (highGiRatio > 0.15) balanceScore -= 3;
    balanceScore = Math.max(4, balanceScore);

    const fiberRatio = totals.fiber / Math.max(1, targets.targetFiber);
    let fiberScore = Math.min(12, Math.round(fiberRatio * 12));
    fiberScore += uniqueFoods.size >= 7 ? 3 : (uniqueFoods.size >= 5 ? 2 : 1);
    fiberScore = Math.min(15, fiberScore);

    let cleanScore = 10;
    if (totals.sodium > 2300) cleanScore -= 4;
    else if (totals.sodium > 1800) cleanScore -= 2;
    if (indulgeCount > 0) cleanScore -= Math.min(6, indulgeCount * 4);
    cleanScore = Math.max(1, cleanScore);

    const score = Math.min(100, Math.max(10, calScore + proteinScore + balanceScore + fiberScore + cleanScore));
    let grade = 'A', gradeLabel = '达标', gradeColor = '#0D9488';
    if (score >= 90) { grade = 'S'; gradeLabel = '极佳'; gradeColor = '#059669'; }
    else if (score >= 80) { grade = 'A'; gradeLabel = '达标'; gradeColor = '#0D9488'; }
    else if (score >= 68) { grade = 'B'; gradeLabel = '良好'; gradeColor = '#0284C7'; }
    else if (score >= 52) { grade = 'C'; gradeLabel = '偏失衡'; gradeColor = '#D97706'; }
    else { grade = 'D'; gradeLabel = '预警'; gradeColor = '#DC2626'; }

    const alerts = [];

    if (totals.kcal < targets.safeMinKcal) {
      const gap = targets.safeMinKcal - totals.kcal;
      alerts.push({
        level: 'red',
        code: 'BELOW_BMR',
        title: `低于基础代谢底线 ${gap} kcal`,
        detail: `最低需 ${targets.safeMinKcal} kcal，避免掉肌肉与代谢下降`,
        fixLabel: '补足加餐',
        fixAction: { type: 'add_bundle', slot: 'snack', items: [{ foodId: 'whole_wheat_bread', grams: 70 }, { foodId: 'greek_yogurt', grams: 150 }, { foodId: 'mixed_nuts', grams: 15 }] }
      });
    }

    if (totals.kcal > targets.targetKcal + 250) {
      const over = totals.kcal - targets.targetKcal;
      alerts.push({
        level: 'red',
        code: 'OVER_BUDGET',
        title: `超出该日预算 ${over} kcal`,
        detail: '可删减高热项，或启用 48 小时温和对冲',
        fixLabel: '对冲微调',
        fixAction: { type: 'open_rescue', excess: over }
      });
    }

    if (totals.fat < 30 && totals.kcal >= 700) {
      alerts.push({
        level: 'red',
        code: 'LOW_FAT',
        title: `脂肪偏低 (${totals.fat}g < 30g)`,
        detail: '影响激素与精力，建议补充优质油脂',
        fixLabel: '+坚果20g',
        fixAction: { type: 'add_food', slot: 'snack', foodId: 'mixed_nuts', grams: 20 }
      });
    }

    if (totals.carbs < 55 && totals.kcal >= 700) {
      alerts.push({
        level: 'red',
        code: 'EXTREME_LOW_CARB',
        title: `碳水过低 (${totals.carbs}g)`,
        detail: '易训练无力，建议补一份慢碳主食',
        fixLabel: '+紫薯150g',
        fixAction: { type: 'add_food', slot: 'lunch', foodId: 'purple_potato', grams: 150 }
      });
    }

    if (totals.protein < targets.targetProtein * 0.82) {
      const pGap = Math.round(targets.targetProtein - totals.protein);
      alerts.push({
        level: 'amber',
        code: 'LOW_PROTEIN',
        title: `蛋白缺口 ${pGap}g`,
        detail: `目标 ${targets.targetProtein}g，防肌肉流失`,
        fixLabel: '+虾仁150g',
        fixAction: { type: 'add_food', slot: 'dinner', foodId: 'shrimp', grams: 150 }
      });
    }

    if (indulgeCount > 0) {
      alerts.push({
        level: 'amber',
        code: 'INDULGE_DETECTED',
        title: '含高糖/高油食物',
        detail: '建议配绿叶菜控糖并多喝温水',
        fixLabel: '+西兰花150g',
        fixAction: { type: 'add_food', slot: 'dinner', foodId: 'broccoli', grams: 150 }
      });
    }

    if (totals.fiber < targets.targetFiber * 0.62 && totals.kcal >= 800) {
      alerts.push({
        level: 'amber',
        code: 'LOW_FIBER',
        title: `膳食纤维不足 (${totals.fiber}g)`,
        detail: `目标 ${targets.targetFiber}g，增加蔬菜延长饱腹`,
        fixLabel: '+杂菌150g',
        fixAction: { type: 'add_food', slot: 'lunch', foodId: 'mushrooms', grams: 150 }
      });
    }

    if (highGiRatio > 0.22) {
      alerts.push({
        level: 'amber',
        code: 'HIGH_GI',
        title: '高GI碳水占比偏高',
        detail: '可将精制主食点击「换」为糙米或紫薯'
      });
    }

    if (totals.sodium > 2200) {
      alerts.push({
        level: 'amber',
        code: 'HIGH_SODIUM',
        title: `钠偏高 (${totals.sodium}mg)`,
        detail: '次日可能短时储水，多喝水补钾即可'
      });
    }

    if (alerts.length === 0) {
      alerts.push({
        level: 'green',
        code: 'ALL_GOOD',
        title: '营养把关通过',
        detail: `符合${targets.dayDietTag}目标 · 食材 ${uniqueFoods.size} 种`
      });
    }

    const statusDot = alerts.some(a => a.level === 'red') ? 'red'
      : (alerts.some(a => a.level === 'amber') ? 'amber' : 'green');

    return {
      totals, slotTotals, score, grade, gradeLabel, gradeColor, statusDot,
      uniqueCount: uniqueFoods.size,
      dimensions: [
        { name: '热量', score: calScore, max: 30 },
        { name: '蛋白', score: proteinScore, max: 25 },
        { name: '碳脂', score: balanceScore, max: 20 },
        { name: '纤维', score: fiberScore, max: 15 },
        { name: '洁净', score: cleanScore, max: 10 }
      ],
      alerts
    };
  }

  // 6. 智能等值换菜
  function findSmartSwaps(food, currentGrams, foodDb) {
    const currentMacros = calcItemMacros(food, currentGrams);
    const candidates = foodDb.filter(f =>
      f.id !== food.id &&
      !f.warningTag &&
      (f.swapGroup === food.swapGroup || f.category === food.category)
    );

    return candidates.slice(0, 6).map(cand => {
      let targetGrams;
      if (food.category === 'protein' && cand.protein > 3) {
        targetGrams = Math.round((currentMacros.protein / cand.protein) * 100);
      } else {
        targetGrams = Math.round((currentMacros.kcal / Math.max(cand.kcal, 20)) * 100);
      }
      targetGrams = Math.max(20, Math.min(350, Math.round(targetGrams / 10) * 10));
      const newMacros = calcItemMacros(cand, targetGrams);
      return { food: cand, grams: targetGrams, macros: newMacros, kcalDiff: newMacros.kcal - currentMacros.kcal };
    });
  }

  // 7. 7日采购/备餐清单汇总
  function calcWeeklyPrepSummary(weekMeals, foodMap) {
    const agg = {};
    weekMeals.forEach(dayMeals => {
      Object.values(dayMeals).flat().forEach(it => {
        const f = foodMap[it.foodId];
        if (!f || f.category === 'dining') return;
        if (!agg[f.id]) agg[f.id] = { food: f, totalGrams: 0, times: 0 };
        agg[f.id].totalGrams += it.grams;
        agg[f.id].times += 1;
      });
    });

    const groups = { protein: [], carb: [], veggie: [], fat: [] };
    Object.values(agg).forEach(entry => {
      if (groups[entry.food.category]) groups[entry.food.category].push(entry);
    });
    Object.values(groups).forEach(arr => arr.sort((a, b) => b.totalGrams - a.totalGrams));
    return groups;
  }

  // 8. 自定义「练 + 吃」方案联合安全把关引擎
  function validateCustomPlan(config, profile, deps) {
    const { DIET_STRATEGIES: DS } = getDeps(deps);
    const base = calcBaseMetabolism(profile);
    const strat = DS[config.dietStrategy] || DS.balanced || { trainDeficitDelta: 0, restDeficitDelta: 60 };
    const issues = [];
    const autoFix = JSON.parse(JSON.stringify(config));
    let score = 100;

    const activeDays = config.schedule.filter(d => d !== 'rest' && d !== 'stretch').length;
    const highImpactDays = config.schedule.filter(d => d === 'hiit').length;

    // 规则 1：低 BMI 拦截减脂
    if (base.bmi < 18.5 && config.goal === 'fat_loss') {
      score -= 40;
      issues.push({
        level: 'red',
        title: `BMI ${base.bmi} 偏瘦，禁止开启减脂`,
        detail: '已低于健康体重下限，建议改为塑形或微增肌'
      });
      autoFix.goal = 'muscle_gain';
      autoFix.dietStrategy = 'lean_surplus';
      autoFix.deficit = -150;
      autoFix.weeklyRate = 0;
    }

    // 规则 2：校验本周热量最低日（如休息日低碳）是否跌破基础代谢
    const maxDeficitDay = config.deficit + Math.max(0, strat.restDeficitDelta || 0);
    const minDayKcal = base.tdee - maxDeficitDay;
    const trainDayKcal = base.tdee - (config.deficit + (strat.trainDeficitDelta || 0));
    if (config.goal === 'fat_loss' && minDayKcal < base.safeMinKcal) {
      score -= 35;
      const maxSafeBaseDeficit = Math.max(150, base.tdee - base.safeMinKcal - Math.max(0, strat.restDeficitDelta || 0));
      issues.push({
        level: 'red',
        title: `休息日热量 (${minDayKcal} kcal) 低于安全底线 (${base.safeMinKcal} kcal)`,
        detail: `基础缺口不应超过 ${maxSafeBaseDeficit} kcal，否则易掉肌肉`
      });
      autoFix.deficit = maxSafeBaseDeficit;
    }

    // 规则 3：减重速率把关
    const maxSafeRate = +(Math.min(1.0, Math.max(0.4, profile.weight * 0.01))).toFixed(2);
    if (config.goal === 'fat_loss' && config.weeklyRate > maxSafeRate) {
      const extreme = config.weeklyRate > maxSafeRate * 1.35;
      score -= extreme ? 25 : 14;
      issues.push({
        level: extreme ? 'red' : 'amber',
        title: `目标周降 ${config.weeklyRate}kg 过快（上限 ${maxSafeRate}kg）`,
        detail: '建议控制在体重 0.5%~1%/周，减少反弹风险'
      });
      autoFix.weeklyRate = maxSafeRate;
    }

    // 规则 4：练吃匹配检测（如碳水循环却几乎不训练）
    if (config.dietStrategy === 'carb_cycle' && activeDays < 3) {
      score -= 12;
      issues.push({
        level: 'amber',
        title: '饮食与训练不匹配：碳循环需至少 3 个训练日',
        detail: '当前训练日偏少，建议改用「均衡控卡」或增至 3~4 练'
      });
      autoFix.dietStrategy = 'balanced';
    }

    // 规则 5：过度训练 / 零休息日
    if (activeDays === 7) {
      score -= 30;
      issues.push({
        level: 'red',
        title: '每周 7 天无休息日',
        detail: '缺乏恢复会升高皮质醇，至少保留 1~2 天休息/拉伸'
      });
      autoFix.schedule[2] = 'rest';
      autoFix.schedule[6] = 'stretch';
    } else if (activeDays < 2) {
      score -= 12;
      issues.push({
        level: 'amber',
        title: '每周训练少于 2 天',
        detail: '建议安排至少 2~3 次抗阻或有氧以保住代谢'
      });
      autoFix.schedule[0] = 'upper';
      autoFix.schedule[3] = 'lower';
    }

    // 规则 6：大肌群连续训练冲突
    let consecutiveSame = false;
    for (let i = 0; i < 6; i++) {
      const c = config.schedule[i], n = config.schedule[i + 1];
      if ((c === 'lower' && n === 'lower') || (c === 'upper' && n === 'upper')) {
        consecutiveSame = true;
        autoFix.schedule[i + 1] = c === 'lower' ? 'upper' : 'core';
      }
    }
    if (consecutiveSame) {
      score -= 14;
      issues.push({
        level: 'amber',
        title: '同部位大肌群连续两天训练',
        detail: '大肌群需 48 小时恢复，建议错开部位或穿插有氧'
      });
    }

    // 规则 7：膝盖伤病 / 大基数 HIIT 跳跃拦截
    const hasKneeRisk = (profile.injuries || []).includes('knee') || base.bmi >= 28;
    if (hasKneeRisk && highImpactDays > 0) {
      score -= 30;
      issues.push({
        level: 'red',
        title: '膝盖保护拦截：禁止高冲击 HIIT 跳跃',
        detail: '检测到膝盖不适或大基数，建议替换为「护膝有氧」'
      });
      autoFix.schedule = autoFix.schedule.map(d => d === 'hiit' ? 'low_cardio' : d);
    }

    if (config.durationMin > 90) {
      score -= 10;
      issues.push({
        level: 'amber',
        title: `单次时长 ${config.durationMin} 分钟偏长`,
        detail: '建议 30~60 分钟，避免过度疲劳'
      });
      autoFix.durationMin = 45;
    }

    const hasRed = issues.some(i => i.level === 'red');
    const hasAmber = issues.some(i => i.level === 'amber');
    const status = hasRed ? 'blocked' : (hasAmber ? 'warn' : 'safe');

    if (issues.length === 0) {
      issues.push({
        level: 'green',
        title: '练与吃安全把关全部通过',
        detail: `训练日 ${trainDayKcal} kcal / 休息日 ${minDayKcal} kcal · 每周 ${activeDays} 练`
      });
    }

    const weightDiff = Math.abs(profile.weight - profile.targetWeight);
    const effectiveRate = config.goal === 'fat_loss' ? Math.max(0.25, (config.deficit * 7) / 7700) : 0.25;
    const estimatedWeeks = weightDiff > 0.2 ? Math.ceil(weightDiff / effectiveRate) : 4;

    return {
      status,
      score: Math.max(25, score),
      trainDayKcal,
      restDayKcal: minDayKcal,
      activeDays,
      issues,
      autoFix,
      estimatedWeeks
    };
  }

  // 9. 大餐 48 小时无痛对冲
  function calcCheatMealRescue(excessKcal) {
    const safeExcess = Math.max(150, Math.min(2000, Math.round(excessKcal)));
    const fatEquivGrams = Math.round((safeExcess / 7700) * 1000);
    const perDayTrim = Math.min(220, Math.round((safeExcess * 0.55) / 2));
    const walkMinutes = Math.min(45, Math.max(15, Math.round((safeExcess * 0.45) / 2 / 4.5)));

    return {
      excessKcal: safeExcess,
      fatEquivGrams,
      perDayTrim,
      walkMinutes,
      reassurance: `超出 ${safeExcess} kcal 理论仅折合 ${fatEquivGrams}g 脂肪。明早秤上若上涨 1kg，80% 为高钠与糖原储水，2~3 天自然回落。`,
      steps: [
        `未来 2 天每天温和微调 -${perDayTrim} kcal（约少半碗主食），绝不绝食`,
        `明后两天餐后各快走 ${walkMinutes} 分钟`,
        `明日饮水 +500ml，晚餐选菠菜/芦笋/黄瓜高钾排水肿`
      ]
    };
  }

  // 10. 个人身体报告生成引擎（汇总整周 7 天饮食与训练）
  function generateBodyReport(state, activePlan, foodMap, deps) {
    const { profile, weightHistory, weekMeals, waterMl, steps, sleepHours, streakDays, completedWorkoutDays } = state;
    const base = calcBaseMetabolism(profile);

    // 统计本周 7 天平均饮食分与蛋白达标率
    let sumScore = 0, sumProteinPct = 0, validDays = 0;
    for (let i = 0; i < 7; i++) {
      const t = calcDayTargets(profile, activePlan, i, 'normal', (completedWorkoutDays || []).includes(i), deps);
      const ev = evaluateDiet(weekMeals[i] || { breakfast: [], lunch: [], dinner: [], snack: [] }, t, foodMap);
      if (ev.score > 0) {
        sumScore += ev.score;
        sumProteinPct += Math.min(100, Math.round((ev.totals.protein / Math.max(1, t.targetProtein)) * 95));
        validDays++;
      }
    }

    const dietAxis = validDays > 0 ? Math.round(sumScore / validDays) : 70;
    const proteinAxis = validDays > 0 ? Math.round(sumProteinPct / validDays) : 70;
    const plannedTrainDays = Math.max(1, activePlan.schedule.filter(d => d !== 'rest' && d !== 'stretch').length);
    const doneCount = (completedWorkoutDays || []).length;
    const workoutAxis = Math.min(100, Math.round((doneCount / plannedTrainDays) * 90) + 10);
    const recoveryAxis = Math.min(100, Math.round((sleepHours >= 7 ? 55 : sleepHours * 7.5) + Math.min(45, (waterMl / base.targetWaterMl) * 45)));

    const firstLog = weightHistory[0] || { weight: profile.startWeight, bodyFat: profile.bodyFat + 1 };
    const latestLog = weightHistory[weightHistory.length - 1] || { weight: profile.weight, bodyFat: profile.bodyFat };
    const weightDelta = +(latestLog.weight - firstLog.weight).toFixed(1);
    const bfDelta = +(latestLog.bodyFat - firstLog.bodyFat).toFixed(1);

    let plateauDetected = false;
    if (weightHistory.length >= 4 && activePlan.goal === 'fat_loss') {
      const recent4 = weightHistory.slice(-4).map(h => h.weight);
      if (Math.max(...recent4) - Math.min(...recent4) <= 0.25) plateauDetected = true;
    }

    const trendAxis = activePlan.goal === 'muscle_gain'
      ? (weightDelta >= 0 ? 88 : 65)
      : (weightDelta < -0.5 ? 92 : (weightDelta <= 0 ? 78 : 62));

    const overallScore = Math.round(dietAxis * 0.28 + proteinAxis * 0.20 + workoutAxis * 0.22 + recoveryAxis * 0.15 + trendAxis * 0.15);

    const prescriptions = [];
    if (base.bmi < 18.5) {
      prescriptions.push('当前偏瘦，保持训练日 150~200 kcal 干净盈余与每周 4 次抗阻训练。');
    } else if (plateauDetected) {
      prescriptions.push('近期体重进入短暂平台期：切勿继续压低热量，本周建议安排 1 天平热量高碳「回碳日」，并将日均步数提升 1500 步。');
    } else if (weightDelta < -0.5) {
      prescriptions.push(`本周期体重稳降 ${Math.abs(weightDelta)} kg，体脂变化 ${bfDelta}%，维持当前练吃节奏即可。`);
    } else {
      prescriptions.push('体重波动平缓，建议核对烹饪油与外卖酱料，确保完成本周计划训练。');
    }

    prescriptions.push(
      proteinAxis >= 82
        ? `7 日平均蛋白达标率 ${proteinAxis}%，保肌效果良好，有助于稳定基础代谢。`
        : `7 日蛋白达标率 ${proteinAxis}% 偏低，每餐建议补足 1 掌心优质蛋白（虾/鱼/瘦牛肉/蛋）。`
    );

    prescriptions.push(
      sleepHours < 7
        ? `近期睡眠 ${sleepHours}h 偏短，易升高皮质醇与甜食渴望，建议提前 30 分钟入睡。`
        : `睡眠 ${sleepHours}h、日均 ${steps} 步与本周训练完成 ${doneCount}/${plannedTrainDays} 次，恢复节律稳定。`
    );

    return {
      generatedAt: '2026-12-05',
      overallScore,
      beatPercent: Math.min(98, Math.max(45, overallScore - 4)),
      meta: base,
      activePlan,
      weightDelta,
      bfDelta,
      doneCount,
      plannedTrainDays,
      streakDays,
      musclePreservation: proteinAxis >= 80 ? '保肌优秀' : '建议补蛋白',
      plateauDetected,
      radar: [
        { label: '7日饮食', value: dietAxis },
        { label: '蛋白质量', value: proteinAxis },
        { label: '训练履约', value: workoutAxis },
        { label: '睡眠饮水', value: recoveryAxis },
        { label: '体态趋势', value: trendAxis }
      ],
      prescriptions
    };
  }

  return {
    calcBaseMetabolism,
    calcDayTargets,
    buildWeekMealsForPlan,
    calcItemMacros,
    evaluateDiet,
    findSmartSwaps,
    calcWeeklyPrepSummary,
    validateCustomPlan,
    calcCheatMealRescue,
    generateBodyReport
  };
})();

if (typeof module !== 'undefined') {
  module.exports = FitEngine;
}
