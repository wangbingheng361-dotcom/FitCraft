/**
 * 轻塑 FitCraft v2.0 — 交互状态与视图层
 * 零 emoji、克制精简、练吃一体化、7日周计划可执行
 */

const App = (() => {
  const STORAGE_KEY = 'fitcraft_v2_state';

  const SVG = {
    chevron: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6"/></svg>',
    plus: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>',
    close: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12"/></svg>',
    check: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>',
    play: '<svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><polygon points="6 4 20 12 6 20 6 4"/></svg>',
    swap: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m16 3 4 4-4 4"/><path d="M20 7H4"/><path d="m8 21-4-4 4-4"/><path d="M4 17h16"/></svg>',
    copy: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>',
    list: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></svg>',
    shield: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>'
  };

  function foodThumb(foodId, cls = 'food-thumb') {
    const f = FOOD_MAP[foodId];
    const alt = f ? f.name : '';
    return `<img class="${cls}" src="assets/foods/${foodId}.jpg" alt="${alt}" loading="lazy" />`;
  }

  let state = null;
  let activeTab = 'today'; // today | diet | plan | body
  let selectedDayIdx = TODAY_INDEX; // 0..6 (周一..周日)，饮食页与方案页联动支持任意天
  let planSubTab = 'execute'; // execute | library | custom
  let bodySubTab = 'report'; // report | profile
  let portionMode = 'grams'; // grams | hand
  let activePersonaKey = 'linwan';

  let pickerState = { dayIdx: TODAY_INDEX, slotId: 'lunch', cat: 'all', query: '' };
  let workoutTimer = null;
  let workoutState = null;

  const TAB_TITLES = {
    today: '今日',
    diet: '饮食规划',
    plan: '执行方案',
    body: '身体与报告'
  };

  function getPlanById(id) {
    return BUILTIN_PLANS.find(p => p.id === id) || BUILTIN_PLANS[0];
  }

  function createStateFromPersona(key) {
    const preset = JSON.parse(JSON.stringify(PERSONA_PRESETS[key] || PERSONA_PRESETS.linwan));
    const plan = getPlanById(preset.activePlanId);
    const weekMeals = FitEngine.buildWeekMealsForPlan(plan, preset.profile, FOOD_MAP);

    return {
      personaKey: key,
      profile: preset.profile,
      activePlanId: preset.activePlanId,
      customPlanActive: false,
      customPlan: {
        name: '我的自定义方案',
        tag: '自定义已校验',
        goal: 'fat_loss',
        durationWeeks: 4,
        currentWeek: 1,
        dietStrategy: 'carb_cycle',
        weeklyRate: 0.5,
        deficit: 350,
        durationMin: 40,
        intensity: 'medium',
        phases: [
          { week: 1, title: '适应启动', desc: '熟悉自定义节奏，建立饮食记录' },
          { week: 2, title: '稳定执行', desc: '按练吃日历精准执行' },
          { week: 3, title: '阶段微调', desc: '结合体重趋势动态修正热量' },
          { week: 4, title: '复盘评估', desc: '生成周期报告并规划下阶段' }
        ],
        schedule: ['upper', 'cardio', 'rest', 'lower', 'core', 'rest', 'stretch']
      },
      readiness: preset.readiness,
      waterMl: preset.waterMl,
      steps: preset.steps,
      sleepHours: preset.sleepHours,
      streakDays: preset.streakDays,
      completedWorkoutDays: preset.completedWorkoutDays || [],
      weekMeals,
      weightHistory: preset.weightHistory
    };
  }

  function loadState() {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved) {
        const parsed = JSON.parse(saved);
        if (parsed && Array.isArray(parsed.weekMeals) && parsed.weekMeals.length === 7) {
          state = parsed;
          activePersonaKey = state.personaKey || 'linwan';
          return;
        }
      }
    } catch (e) { /* ignore */ }
    state = createStateFromPersona('linwan');
  }

  function saveState() {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (e) { /* ignore */ }
  }

  function getActivePlan() {
    if (state.customPlanActive) {
      return { ...state.customPlan, id: 'custom' };
    }
    return getPlanById(state.activePlanId);
  }

  function getDayContext(dayIdx) {
    const plan = getActivePlan();
    const isToday = dayIdx === TODAY_INDEX;
    const workoutDone = (state.completedWorkoutDays || []).includes(dayIdx);
    const readiness = isToday ? state.readiness : 'normal';
    const targets = FitEngine.calcDayTargets(state.profile, plan, dayIdx, readiness, workoutDone);
    const meals = state.weekMeals[dayIdx] || { breakfast: [], lunch: [], dinner: [], snack: [] };
    const diet = FitEngine.evaluateDiet(meals, targets, FOOD_MAP);
    return { plan, dayIdx, isToday, workoutDone, targets, meals, diet };
  }

  function showToast(msg) {
    const root = document.getElementById('toastRoot');
    root.innerHTML = `<div class="toast">${msg}</div>`;
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => { root.innerHTML = ''; }, 2200);
  }

  function closeModal() {
    if (workoutTimer) { clearInterval(workoutTimer); workoutTimer = null; }
    document.getElementById('modalRoot').innerHTML = '';
  }

  function openSheet(title, bodyHtml, isFull = false) {
    document.getElementById('modalRoot').innerHTML = `
      <div class="sheet-mask" onclick="if(event.target===this) App.closeModal()">
        <div class="sheet ${isFull ? 'full' : ''}">
          <div class="sheet-bar"></div>
          <div class="sheet-head">
            <div class="sheet-title">${title}</div>
            <button class="sheet-close" onclick="App.closeModal()">${SVG.close}</button>
          </div>
          <div class="sheet-body">${bodyHtml}</div>
        </div>
      </div>
    `;
  }

  // ==================== 通用组件：7天周历条 ====================
  function renderWeekStrip(mode) {
    const plan = getActivePlan();
    return `
      <div class="week-strip">
        ${WEEK_DATES.map(d => {
          const isSel = selectedDayIdx === d.idx;
          const wtId = plan.schedule[d.idx] || 'rest';
          const wt = WORKOUT_LIBRARY[wtId] || WORKOUT_LIBRARY.rest;
          const isDone = (state.completedWorkoutDays || []).includes(d.idx);
          const t = FitEngine.calcDayTargets(state.profile, plan, d.idx, d.idx === TODAY_INDEX ? state.readiness : 'normal', isDone);
          const ev = FitEngine.evaluateDiet(state.weekMeals[d.idx], t, FOOD_MAP);

          const subText = mode === 'plan'
            ? wt.short
            : (ev.score > 0 ? `${ev.score}分` : '-');

          const dotCls = mode === 'plan'
            ? (isDone ? 'dot-green' : (wtId === 'rest' ? 'dot-gray' : 'dot-amber'))
            : `dot-${ev.statusDot}`;

          return `
            <button class="wday-btn ${isSel ? 'selected' : ''}" onclick="App.selectDay(${d.idx})">
              <span class="wday-wk">${d.isToday ? '今' : d.shortWk}</span>
              <span class="wday-num">${d.date.split('/')[1]}</span>
              <span class="wday-sub">${subText}</span>
              <span class="status-dot ${dotCls}"></span>
            </button>
          `;
        }).join('')}
      </div>
    `;
  }

  function renderMacroRow(name, cur, target, color) {
    const pct = Math.min(100, Math.round((cur / Math.max(1, target)) * 100));
    return `
      <div>
        <div class="m-line">
          <span class="m-k">${name}</span>
          <span class="m-v">${cur}g <span>/ ${target}g</span></span>
        </div>
        <div class="bar-bg"><div class="bar-fg" style="width:${pct}%; background:${color};"></div></div>
      </div>
    `;
  }

  // ==================== TAB 1: 今日 (TODAY) ====================
  function renderToday() {
    const ctx = getDayContext(TODAY_INDEX);
    const { plan, targets, diet, workoutDone } = ctx;
    const p = state.profile;
    const remain = targets.targetKcal - diet.totals.kcal;
    const pct = Math.min(100, Math.round((diet.totals.kcal / Math.max(1, targets.targetKcal)) * 100));
    const dash = 2 * Math.PI * 42;
    const offset = dash * (1 - pct / 100);
    const ringCol = diet.totals.kcal > targets.targetKcal + 200 ? '#DC2626'
      : (diet.totals.kcal < targets.safeMinKcal ? '#D97706' : '#0D9488');

    const waterCups = Math.min(8, Math.round(state.waterMl / 250));
    const todayW = (state.readiness === 'tired' || state.readiness === 'period')
      ? WORKOUT_LIBRARY.stretch
      : targets.workout;

    const topAlert = diet.alerts[0];

    return `
      <!-- 顶部精简问候与状态切换 -->
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; padding:0 2px;">
        <div>
          <div style="font-size:17px; font-weight:800; color:var(--ink-1);">12月5日 · 周六</div>
          <div style="font-size:12px; color:var(--ink-3); margin-top:1px;">${plan.name} · 第 ${plan.currentWeek}/${plan.durationWeeks} 周 · 连续 ${state.streakDays} 天</div>
        </div>
        <select class="proto-select" style="padding:5px 8px;" onchange="App.setReadiness(this.value)" aria-label="今日状态">
          <option value="normal" ${state.readiness === 'normal' ? 'selected' : ''}>状态：标准</option>
          <option value="energetic" ${state.readiness === 'energetic' ? 'selected' : ''}>状态：充沛</option>
          <option value="tired" ${state.readiness === 'tired' ? 'selected' : ''}>状态：疲惫降档</option>
          <option value="period" ${state.readiness === 'period' ? 'selected' : ''}>状态：生理期护养</option>
        </select>
      </div>

      ${targets.readinessNote ? `
        <div class="guard-row amber" style="margin-bottom:10px;">
          <div>
            <div class="guard-t">${targets.readinessNote}</div>
          </div>
        </div>
      ` : ''}

      <!-- 今日热量与营养素 -->
      <div class="card">
        <div class="card-head">
          <div>
            <div class="card-title">今日热量预算</div>
            <div class="card-meta">${targets.dayDietTag}</div>
          </div>
          <button class="link-btn" onclick="App.goToDietDay(${TODAY_INDEX})">搭配饮食 ${SVG.chevron}</button>
        </div>

        <div class="cal-summary">
          <div class="ring-box">
            <svg width="106" height="106" viewBox="0 0 106 106">
              <circle cx="53" cy="53" r="42" fill="none" stroke="#ECEEF2" stroke-width="8"/>
              <circle cx="53" cy="53" r="42" fill="none" stroke="${ringCol}" stroke-width="8"
                stroke-linecap="round" stroke-dasharray="${dash.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"
                transform="rotate(-90 53 53)"/>
            </svg>
            <div class="ring-inner">
              <div class="ring-big" style="color:${remain < -200 ? 'var(--red)' : 'var(--ink-1)'}">${remain >= 0 ? remain : '+' + Math.abs(remain)}</div>
              <div class="ring-cap">${remain >= 0 ? '还可吃 kcal' : '已超出 kcal'}</div>
            </div>
          </div>
          <div class="macro-stack">
            ${renderMacroRow('蛋白质', diet.totals.protein, targets.targetProtein, '#2563EB')}
            ${renderMacroRow('碳水', diet.totals.carbs, targets.targetCarbs, '#0D9488')}
            ${renderMacroRow('脂肪', diet.totals.fat, targets.targetFat, '#D97706')}
          </div>
        </div>

        <div style="display:flex; justify-content:space-between; margin-top:12px; padding-top:10px; border-top:1px solid var(--line); font-size:11.5px; color:var(--ink-2);">
          <span>已摄入 <strong>${diet.totals.kcal}</strong> / ${targets.targetKcal}</span>
          <span>评分 <strong style="color:${diet.gradeColor}">${diet.score}分 (${diet.grade})</strong></span>
          <span>运动 <strong>+${targets.extraBurn}</strong></span>
        </div>

        ${(() => {
          const uniqueIds = [...new Set(Object.values(ctx.meals).flat().map(it => it.foodId))].slice(0, 7);
          if (!uniqueIds.length) return '';
          return `
            <div class="today-food-strip" onclick="App.goToDietDay(${TODAY_INDEX})" style="cursor:pointer;">
              <div class="today-food-thumbs">
                ${uniqueIds.map(id => `<img src="assets/foods/${id}.jpg" alt="${FOOD_MAP[id]?.name || ''}" />`).join('')}
              </div>
              <span style="font-size:11px; color:var(--ink-3); flex-shrink:0;">共 ${diet.uniqueCount} 种食材</span>
            </div>
          `;
        })()}
      </div>

      ${topAlert && topAlert.level !== 'green' ? `
        <div class="guard-row ${topAlert.level}">
          <div style="min-width:0;">
            <div class="guard-t">${topAlert.title}</div>
            <div class="guard-d">${topAlert.detail}</div>
          </div>
          ${topAlert.fixLabel ? `<button class="btn btn-xs ${topAlert.level === 'red' ? 'btn-danger-soft' : 'btn-amber-soft'}" onclick="App.applyDietFix(${TODAY_INDEX}, 0)">${topAlert.fixLabel}</button>` : ''}
        </div>
      ` : ''}

      <!-- 今日执行课表（来自当前方案） -->
      <div class="card">
        <div class="card-head">
          <div>
            <div class="card-title">今日训练 · ${todayW.label}</div>
            <div class="card-meta">${todayW.durationMin > 0 ? `${todayW.durationMin} 分钟 · 约 ${todayW.kcal} kcal · ${todayW.exercises.length} 个动作` : todayW.focus}</div>
          </div>
          <span class="tag ${workoutDone ? 'tag-brand' : 'tag-blue'}">${workoutDone ? '已完成' : '待执行'}</span>
        </div>

        <div style="margin-bottom:11px;">
          ${todayW.exercises.slice(0, 3).map((ex, i) => `
            <div style="display:flex; justify-content:space-between; font-size:12.5px; padding:5px 0; color:var(--ink-2);">
              <span>${i + 1}. ${ex.name}</span>
              <span style="color:var(--ink-3);">${ex.sets}组 × ${ex.reps}</span>
            </div>
          `).join('')}
          ${todayW.exercises.length > 3 ? `<div style="font-size:11.5px; color:var(--ink-3); padding-top:3px;">另有 ${todayW.exercises.length - 3} 个动作...</div>` : ''}
        </div>

        <div style="display:flex; gap:8px;">
          ${todayW.id !== 'rest' ? `
            <button class="btn ${workoutDone ? 'btn-soft' : 'btn-primary'} btn-sm" style="flex:1" onclick="App.openWorkoutPlayer(${TODAY_INDEX})">
              ${SVG.play} ${workoutDone ? '再次跟练' : '开始训练'}
            </button>
          ` : `
            <button class="btn btn-soft btn-sm" style="flex:1" onclick="App.toggleWorkoutDayDone(${TODAY_INDEX})">
              ${workoutDone ? '已记录休息日步行' : '标记今日步数达标'}
            </button>
          `}
          <button class="btn btn-ghost btn-sm" onclick="App.goToPlanDay(${TODAY_INDEX})">完整周计划</button>
        </div>
      </div>

      <!-- 饮水与体重两栏 -->
      <div class="grid-2" style="margin-bottom:10px;">
        <div class="card card-tight" style="margin-bottom:0;">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <span style="font-size:12px; font-weight:700; color:var(--ink-2);">饮水</span>
            <button class="btn btn-soft btn-xs" onclick="App.addWater(250)">+250ml</button>
          </div>
          <div style="font-size:19px; font-weight:800; margin-top:6px;">${state.waterMl}<span style="font-size:11px; font-weight:500; color:var(--ink-3);"> / ${targets.targetWaterMl}</span></div>
          <div class="water-bars">
            ${Array.from({ length: 8 }).map((_, i) => `<div class="${i < waterCups ? 'on' : ''}"></div>`).join('')}
          </div>
        </div>

        <div class="card card-tight" style="margin-bottom:0;">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <span style="font-size:12px; font-weight:700; color:var(--ink-2);">体重</span>
            <button class="btn btn-ghost btn-xs" onclick="App.openWeightModal()">记录</button>
          </div>
          <div style="font-size:19px; font-weight:800; margin-top:6px;">${p.weight}<span style="font-size:11px; font-weight:500; color:var(--ink-3);"> kg</span></div>
          <div style="font-size:11px; color:var(--ink-3); margin-top:6px;">距目标 ${Math.abs(p.weight - p.targetWeight).toFixed(1)} kg · ${state.steps} 步</div>
        </div>
      </div>

      <!-- 快捷服务条 -->
      <div class="grid-2">
        <button class="btn btn-outline btn-sm" onclick="App.openCheatRescueModal()">聚餐吃超对冲</button>
        <button class="btn btn-outline btn-sm" onclick="App.openBodyReportModal()">生成个人身体报告</button>
      </div>
    `;
  }

  // ==================== TAB 2: 饮食规划 (7天任意天搭配 + 方案联动 + 把关) ====================
  function renderDiet() {
    const ctx = getDayContext(selectedDayIdx);
    const { targets, meals, diet } = ctx;
    const dMeta = WEEK_DATES[selectedDayIdx];

    return `
      <!-- 7天周历选择条（可规划周一到周日任意一天） -->
      ${renderWeekStrip('diet')}

      <!-- 该日方案联动目标 + 实时评分卡 -->
      <div class="card">
        <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:10px;">
          <div>
            <div style="display:flex; align-items:center; gap:6px;">
              <span style="font-size:15px; font-weight:800;">${dMeta.wk} (${dMeta.date})</span>
              <span class="tag ${targets.isTrainingDay ? 'tag-blue' : 'tag-gray'}">${targets.dayDietTag}</span>
            </div>
            <div style="font-size:12px; color:var(--ink-2); margin-top:4px;">
              已配 <strong>${diet.totals.kcal}</strong> / ${targets.targetKcal} kcal · 蛋白 ${diet.totals.protein}/${targets.targetProtein}g · 碳 ${diet.totals.carbs}g · 脂 ${diet.totals.fat}g
            </div>
            <div style="font-size:11px; color:var(--ink-3); margin-top:2px;">
              纤维 ${diet.totals.fiber}/${targets.targetFiber}g · 钠 ${diet.totals.sodium}mg · 联动课表：${targets.workout.label}
            </div>
          </div>
          <div style="text-align:right; flex-shrink:0;">
            <div style="font-size:24px; font-weight:800; line-height:1; color:${diet.gradeColor}">${diet.score}</div>
            <div style="font-size:10.5px; color:var(--ink-3); margin-top:2px;">${diet.grade} · ${diet.gradeLabel}</div>
          </div>
        </div>

        <!-- 5维紧凑指标条 -->
        <div style="display:grid; grid-template-columns:repeat(5,1fr); gap:6px; margin-top:11px; padding-top:10px; border-top:1px solid var(--line);">
          ${diet.dimensions.map(d => `
            <div>
              <div style="display:flex; justify-content:space-between; font-size:10px; color:var(--ink-3); margin-bottom:3px;">
                <span>${d.name}</span><span>${d.score}</span>
              </div>
              <div class="bar-bg"><div class="bar-fg" style="width:${Math.round((d.score / d.max) * 100)}%; background:var(--brand);"></div></div>
            </div>
          `).join('')}
        </div>
      </div>

      <!-- 实时把关提醒区 -->
      ${diet.alerts.map((a, idx) => `
        <div class="guard-row ${a.level}">
          <div style="min-width:0;">
            <div class="guard-t">${a.title}</div>
            <div class="guard-d">${a.detail}</div>
          </div>
          ${a.fixLabel ? `
            <button class="btn btn-xs ${a.level === 'red' ? 'btn-danger-soft' : 'btn-amber-soft'}" style="flex-shrink:0;" onclick="App.applyDietFix(${selectedDayIdx}, ${idx})">
              ${a.fixLabel}
            </button>
          ` : ''}
        </div>
      `).join('')}

      <!-- 实用操作栏（紧凑无废话） -->
      <div class="grid-3" style="margin:10px 0 6px;">
        <button class="btn btn-outline btn-xs" onclick="App.openInspirationModal()">灵感换餐</button>
        <button class="btn btn-outline btn-xs" onclick="App.openCopyDayModal()">复制至他日</button>
        <button class="btn btn-outline btn-xs" onclick="App.openWeeklyPrepModal()">7日备餐清单</button>
      </div>
      <div class="grid-3" style="margin-bottom:10px;">
        <button class="btn btn-ghost btn-xs" onclick="App.togglePortionMode()">${portionMode === 'grams' ? '切手掌估算' : '切精确克重'}</button>
        <button class="btn btn-ghost btn-xs" onclick="App.openEatingOutModal()">外食红绿灯</button>
        <button class="btn btn-ghost btn-xs" onclick="App.openCheatRescueModal()">大餐对冲</button>
      </div>

      <!-- 四餐明细 -->
      ${MEAL_SLOTS.map(slot => {
        const items = meals[slot.id] || [];
        const st = diet.slotTotals[slot.id] || { kcal: 0 };
        const budget = Math.round(targets.targetKcal * slot.budgetRatio);
        return `
          <div class="meal-box">
            <div class="meal-top">
              <div>
                <span style="font-size:14px; font-weight:700;">${slot.name}</span>
                <span style="font-size:12px; font-weight:700; color:var(--brand-dark); margin-left:6px;">${st.kcal} kcal</span>
                <span style="font-size:11px; color:var(--ink-3); margin-left:4px;">建议 ${budget}</span>
              </div>
              <button class="btn btn-soft btn-xs" onclick="App.openAddFoodModal(${selectedDayIdx}, '${slot.id}')">${SVG.plus} 添加</button>
            </div>

            ${items.length === 0
              ? `<div style="font-size:12px; color:var(--ink-3); padding:7px 0; border-top:1px solid var(--line);">未添加食材</div>`
              : items.map((item, idx) => {
                  const food = FOOD_MAP[item.foodId];
                  if (!food) return '';
                  const m = FitEngine.calcItemMacros(food, item.grams);
                  const qtyText = portionMode === 'grams' ? `${item.grams}g` : food.handDesc;
                  return `
                    <div class="food-item">
                      ${foodThumb(food.id)}
                      <div class="food-info">
                        <div class="food-n">
                          <span>${food.name}</span>
                          ${food.warningTag ? '<span class="tag tag-red" style="font-size:10px;">预警</span>' : ''}
                          ${food.gi === 'high' ? '<span class="tag tag-amber" style="font-size:10px;">高GI</span>' : ''}
                        </div>
                        <div class="food-s">${m.kcal} kcal · 蛋${m.protein} · 碳${m.carbs} · 脂${m.fat}</div>
                      </div>
                      <div class="food-ctrl">
                        <div class="stepper">
                          <button onclick="App.adjustFoodGrams(${selectedDayIdx}, '${slot.id}', ${idx}, -20)">-</button>
                          <span>${qtyText}</span>
                          <button onclick="App.adjustFoodGrams(${selectedDayIdx}, '${slot.id}', ${idx}, 20)">+</button>
                        </div>
                        <button class="mini-act swap" onclick="App.openSmartSwapModal(${selectedDayIdx}, '${slot.id}', ${idx})">换</button>
                        <button class="mini-act del" onclick="App.removeFood(${selectedDayIdx}, '${slot.id}', ${idx})">${SVG.close}</button>
                      </div>
                    </div>
                  `;
                }).join('')
            }
          </div>
        `;
      }).join('')}
    `;
  }

  // ==================== TAB 3: 执行方案 (练+吃一体化执行、5套方案库、自定义把关) ====================
  function renderPlan() {
    return `
      <div class="seg seg-3">
        <button class="${planSubTab === 'execute' ? 'active' : ''}" onclick="App.setPlanSubTab('execute')">当前执行</button>
        <button class="${planSubTab === 'library' ? 'active' : ''}" onclick="App.setPlanSubTab('library')">方案库 (5)</button>
        <button class="${planSubTab === 'custom' ? 'active' : ''}" onclick="App.setPlanSubTab('custom')">自定义把关</button>
      </div>

      ${planSubTab === 'execute' ? renderPlanExecute() : (planSubTab === 'library' ? renderPlanLibrary() : renderCustomPlan())}
    `;
  }

  function renderPlanExecute() {
    const ctx = getDayContext(selectedDayIdx);
    const { plan, targets, meals, diet, workoutDone } = ctx;
    const strat = DIET_STRATEGIES[plan.dietStrategy] || DIET_STRATEGIES.balanced;
    const dMeta = WEEK_DATES[selectedDayIdx];
    const doneDaysCount = (state.completedWorkoutDays || []).length;
    const totalTrainDays = plan.schedule.filter(d => d !== 'rest' && d !== 'stretch').length;

    return `
      <!-- 方案总览与 4 周阶段进度 -->
      <div class="card">
        <div style="display:flex; justify-content:space-between; align-items:flex-start;">
          <div>
            <div style="display:flex; align-items:center; gap:6px;">
              <span style="font-size:15.5px; font-weight:800;">${plan.name}</span>
              <span class="tag tag-brand">执行中</span>
            </div>
            <div style="font-size:11.5px; color:var(--ink-2); margin-top:3px;">
              饮食：${strat.name} · 训练：每周 ${totalTrainDays} 练 · 本周已完成 ${doneDaysCount}/${totalTrainDays}
            </div>
          </div>
        </div>

        <div class="phase-grid">
          ${(plan.phases || []).map(ph => `
            <div class="phase-cell ${ph.week === plan.currentWeek ? 'cur' : ''}" title="${ph.desc}">
              <div class="phase-w">第${ph.week}周</div>
              <div class="phase-t">${ph.title}</div>
            </div>
          `).join('')}
        </div>
        <div style="font-size:11.5px; color:var(--ink-2); margin-top:9px; padding-top:8px; border-top:1px solid var(--line);">
          本周重点：${(plan.phases && plan.phases[(plan.currentWeek || 1) - 1]?.desc) || '稳定执行练与吃计划'}
        </div>
      </div>

      <!-- 7天执行日历（点任意一天看该日完整练+吃明细） -->
      <div class="sec-bar">
        <span>本周 7 天执行日历</span>
        <span style="font-weight:500; color:var(--ink-3);">点击任意天查看练吃明细</span>
      </div>
      ${renderWeekStrip('plan')}

      <!-- 选中日的「训练执行明细」 -->
      <div class="card">
        <div class="card-head">
          <div>
            <div class="card-title">${dMeta.wk}训练 · ${targets.workout.label}</div>
            <div class="card-meta">${targets.workout.durationMin > 0 ? `${targets.workout.durationMin} 分钟 · 约 ${targets.workout.kcal} kcal · ${targets.workout.focus}` : targets.workout.focus}</div>
          </div>
          <span class="tag ${workoutDone ? 'tag-brand' : 'tag-gray'}">${workoutDone ? '已打卡' : '未打卡'}</span>
        </div>

        <div>
          ${targets.workout.exercises.map((ex, i) => `
            <div class="ex-row">
              <div style="display:flex; align-items:center;">
                <span class="ex-idx">${i + 1}</span>
                <div>
                  <div style="font-size:13px; font-weight:600; color:var(--ink-1);">${ex.name}</div>
                  <div style="font-size:11px; color:var(--ink-3);">${ex.muscle}${ex.rest > 0 ? ` · 组间歇 ${ex.rest}s` : ''}</div>
                </div>
              </div>
              <span style="font-size:12px; font-weight:700; color:var(--ink-2);">${ex.sets} × ${ex.reps}</span>
            </div>
          `).join('')}
        </div>

        <div style="display:flex; gap:8px; margin-top:12px;">
          ${targets.workout.id !== 'rest' ? `
            <button class="btn btn-primary btn-sm" style="flex:1" onclick="App.openWorkoutPlayer(${selectedDayIdx})">
              ${SVG.play} 开始该日跟练
            </button>
          ` : ''}
          <button class="btn btn-outline btn-sm" style="${targets.workout.id === 'rest' ? 'flex:1' : ''}" onclick="App.toggleWorkoutDayDone(${selectedDayIdx})">
            ${workoutDone ? '取消打卡' : '直接标记完成'}
          </button>
        </div>
      </div>

      <!-- 选中日的「同步饮食执行明细」 -->
      <div class="card">
        <div class="card-head">
          <div>
            <div class="card-title">${dMeta.wk}饮食 · ${targets.dayDietTag}</div>
            <div class="card-meta">目标 ${targets.targetKcal} kcal · 已配 ${diet.totals.kcal} kcal · 评分 ${diet.score}分</div>
          </div>
          <button class="link-btn" onclick="App.goToDietDay(${selectedDayIdx})">调整该日饮食 ${SVG.chevron}</button>
        </div>

        ${MEAL_SLOTS.map(slot => {
          const list = meals[slot.id] || [];
          const summary = list.map(it => `${FOOD_MAP[it.foodId]?.name || ''}${it.grams}g`).join('、') || '未规划';
          const kcal = diet.slotTotals[slot.id]?.kcal || 0;
          return `
            <div style="display:flex; justify-content:space-between; align-items:center; gap:10px; padding:9px 0; border-top:1px solid var(--line); font-size:12.5px;">
              <div style="display:flex; align-items:center; gap:9px; min-width:0;">
                ${list.length ? `<div class="food-stack">${list.slice(0, 3).map(it => `<img src="assets/foods/${it.foodId}.jpg" alt="" />`).join('')}</div>` : ''}
                <div style="min-width:0;">
                  <span style="font-weight:700; color:var(--ink-1); margin-right:5px;">${slot.name}</span>
                  <span style="color:var(--ink-2);">${summary}</span>
                </div>
              </div>
              <span style="color:var(--ink-3); flex-shrink:0; font-weight:600;">${kcal}</span>
            </div>
          `;
        }).join('')}
      </div>
    `;
  }

  function renderPlanLibrary() {
    return `
      <div style="font-size:12px; color:var(--ink-2); margin-bottom:10px;">
        每套方案均包含「4周阶段节奏 + 饮食策略 + 7日训练与默认餐单」，启用后自动同步整周饮食预算。
      </div>
      ${BUILTIN_PLANS.map(p => {
        const isCur = !state.customPlanActive && state.activePlanId === p.id;
        const strat = DIET_STRATEGIES[p.dietStrategy];
        const activeDays = p.schedule.filter(d => d !== 'rest' && d !== 'stretch').length;
        return `
          <div class="card" style="${isCur ? 'border-color:var(--brand);' : ''}">
            <div style="display:flex; justify-content:space-between; align-items:center;">
              <span style="font-size:15px; font-weight:800;">${p.name}</span>
              <span class="tag ${isCur ? 'tag-brand' : 'tag-gray'}">${isCur ? '执行中' : p.tag}</span>
            </div>
            <div style="font-size:11.5px; color:var(--ink-3); margin-top:3px;">${p.suitableFor}</div>
            <div style="font-size:12.5px; color:var(--ink-2); margin:8px 0; line-height:1.5;">${p.summary}</div>

            <div style="display:flex; gap:6px; flex-wrap:wrap; margin-bottom:10px;">
              <span class="tag tag-blue">饮食：${strat.name}</span>
              <span class="tag tag-gray">每周 ${activeDays} 练</span>
              <span class="tag tag-gray">${p.deficit >= 0 ? `缺口 ${p.deficit}` : `盈余 ${Math.abs(p.deficit)}`} kcal</span>
            </div>

            <div style="display:grid; grid-template-columns:repeat(7,1fr); gap:4px; margin-bottom:11px;">
              ${p.schedule.map((wtId, i) => {
                const wt = WORKOUT_LIBRARY[wtId];
                return `
                  <div style="text-align:center; padding:4px 2px; border-radius:7px; background:var(--bg-subtle);">
                    <div style="font-size:9.5px; color:var(--ink-3);">${WEEK_DATES[i].shortWk}</div>
                    <div style="font-size:10.5px; font-weight:700; color:${wtId === 'rest' ? 'var(--ink-3)' : 'var(--ink-1)'};">${wt.short}</div>
                  </div>
                `;
              }).join('')}
            </div>

            <div style="display:flex; gap:8px;">
              <button class="btn btn-outline btn-sm" style="flex:1" onclick="App.openPlanDetailModal('${p.id}')">查看执行细节</button>
              <button class="btn ${isCur ? 'btn-soft' : 'btn-primary'} btn-sm" style="flex:1" onclick="App.activateBuiltinPlan('${p.id}')">
                ${isCur ? '当前方案' : '启用并同步饮食'}
              </button>
            </div>
          </div>
        `;
      }).join('')}
    `;
  }

  function renderCustomPlan() {
    const cfg = state.customPlan;
    const check = FitEngine.validateCustomPlan(cfg, state.profile);

    const banner = check.status === 'blocked'
      ? { cls: 'red', title: `把关拦截 (${check.score}分) · 存在高风险项` }
      : check.status === 'warn'
        ? { cls: 'amber', title: `风险提示 (${check.score}分) · 建议优化` }
        : { cls: 'green', title: `安全把关通过 (${check.score}分) · 预计 ${check.estimatedWeeks} 周达成` };

    return `
      <!-- 练+吃联合把关结果 -->
      <div class="card" style="padding:12px 13px; border-left:3px solid ${check.status === 'blocked' ? 'var(--red)' : (check.status === 'warn' ? 'var(--amber)' : 'var(--brand)')};">
        <div style="display:flex; justify-content:space-between; align-items:center;">
          <div style="font-size:13.5px; font-weight:800;">${banner.title}</div>
          ${check.status !== 'safe' ? `<button class="btn btn-primary btn-xs" onclick="App.autoFixCustomPlan()">一键修正</button>` : ''}
        </div>
        <div style="font-size:11.5px; color:var(--ink-2); margin-top:3px;">
          训练日 ${check.trainDayKcal} kcal · 休息日 ${check.restDayKcal} kcal · 每周 ${check.activeDays} 练
        </div>
        <div style="margin-top:8px; display:flex; flex-direction:column; gap:6px;">
          ${check.issues.map(iss => `
            <div style="font-size:11.5px; padding:7px 9px; border-radius:8px; background:var(--bg-subtle);">
              <div style="font-weight:700; color:${iss.level === 'red' ? 'var(--red)' : (iss.level === 'amber' ? 'var(--amber)' : 'var(--brand-dark)')}">${iss.title}</div>
              <div style="color:var(--ink-2); margin-top:2px;">${iss.detail}</div>
            </div>
          `).join('')}
        </div>
      </div>

      <!-- 自定义配置：饮食 + 训练联动 -->
      <div class="card">
        <div class="field">
          <div class="field-lbl"><span>目标类型</span></div>
          <div class="chips">
            ${[
              { id: 'fat_loss', l: '减脂降重' },
              { id: 'recomp', l: '紧致塑形' },
              { id: 'muscle_gain', l: '温和增肌' }
            ].map(g => `<button class="chip ${cfg.goal === g.id ? 'on' : ''}" onclick="App.updateCustomField('goal', '${g.id}')">${g.l}</button>`).join('')}
          </div>
        </div>

        <div class="field">
          <div class="field-lbl"><span>配套饮食策略</span><strong>${(DIET_STRATEGIES[cfg.dietStrategy] || DIET_STRATEGIES.balanced).name}</strong></div>
          <div class="chips">
            ${Object.values(DIET_STRATEGIES).map(s => `
              <button class="chip ${cfg.dietStrategy === s.id ? 'on' : ''}" onclick="App.updateCustomField('dietStrategy', '${s.id}')">${s.name}</button>
            `).join('')}
          </div>
          <div style="font-size:11px; color:var(--ink-3); margin-top:5px;">${(DIET_STRATEGIES[cfg.dietStrategy] || DIET_STRATEGIES.balanced).summary}</div>
        </div>

        ${cfg.goal === 'fat_loss' ? `
          <div class="field">
            <div class="field-lbl"><span>期望每周减重速率</span><strong id="lbl_rate">${cfg.weeklyRate} kg/周</strong></div>
            <input type="range" min="0.2" max="1.5" step="0.1" value="${cfg.weeklyRate}"
              oninput="document.getElementById('lbl_rate').textContent=this.value+' kg/周'"
              onchange="App.updateCustomField('weeklyRate', parseFloat(this.value))" />
          </div>

          <div class="field">
            <div class="field-lbl"><span>基础热量缺口</span><strong id="lbl_def">-${cfg.deficit} kcal</strong></div>
            <input type="range" min="150" max="1100" step="50" value="${cfg.deficit}"
              oninput="document.getElementById('lbl_def').textContent='-'+this.value+' kcal'"
              onchange="App.updateCustomField('deficit', parseInt(this.value))" />
          </div>
        ` : ''}

        <div class="field">
          <div class="field-lbl"><span>单次训练时长</span><strong id="lbl_dur">${cfg.durationMin} 分钟</strong></div>
          <input type="range" min="15" max="120" step="5" value="${cfg.durationMin}"
            oninput="document.getElementById('lbl_dur').textContent=this.value+' 分钟'"
            onchange="App.updateCustomField('durationMin', parseInt(this.value))" />
        </div>

        <div class="field">
          <div class="field-lbl"><span>每周 7 天排期（点击切换）</span></div>
          <div style="display:grid; grid-template-columns:repeat(7,1fr); gap:5px;">
            ${cfg.schedule.map((wtId, i) => {
              const wt = WORKOUT_LIBRARY[wtId];
              return `
                <button onclick="App.cycleCustomDay(${i})" style="border:1px solid var(--line-strong); border-radius:9px; padding:6px 2px; background:#fff; cursor:pointer; font-family:inherit;">
                  <div style="font-size:10px; color:var(--ink-3);">${WEEK_DATES[i].shortWk}</div>
                  <div style="font-size:11px; font-weight:700; color:${wt.color}; margin-top:2px;">${wt.short}</div>
                </button>
              `;
            }).join('')}
          </div>
        </div>

        <div class="field" style="margin-bottom:0;">
          <div class="field-lbl"><span>关节/伤病把关标签</span></div>
          <div class="chips">
            <button class="chip ${(state.profile.injuries || []).includes('knee') ? 'warn-on' : ''}" onclick="App.toggleInjury('knee')">膝盖不适</button>
            <button class="chip ${(state.profile.injuries || []).includes('waist') ? 'warn-on' : ''}" onclick="App.toggleInjury('waist')">腰椎敏感</button>
          </div>
        </div>
      </div>

      <button class="btn ${check.status === 'blocked' ? 'btn-ghost' : 'btn-primary'} btn-block"
        ${check.status === 'blocked' ? 'disabled style="opacity:0.55; cursor:not-allowed;"' : ''}
        onclick="App.activateCustomPlan()">
        ${check.status === 'blocked' ? '存在红灯拦截项，请先修正' : '启用自定义方案并同步 7 日饮食'}
      </button>
    `;
  }

  // ==================== TAB 4: 身体与报告 (趋势 + 报告 + 身体档案) ====================
  function renderBody() {
    return `
      <div class="seg">
        <button class="${bodySubTab === 'report' ? 'active' : ''}" onclick="App.setBodySubTab('report')">趋势与报告</button>
        <button class="${bodySubTab === 'profile' ? 'active' : ''}" onclick="App.setBodySubTab('profile')">身体档案</button>
      </div>

      ${bodySubTab === 'report' ? renderBodyTrendAndReport() : renderProfileEditor()}
    `;
  }

  function renderBodyTrendAndReport() {
    const base = FitEngine.calcBaseMetabolism(state.profile);
    const p = state.profile;
    const hist = state.weightHistory;
    const delta = hist.length >= 2 ? +(hist[hist.length - 1].weight - hist[0].weight).toFixed(1) : 0;

    return `
      <!-- 报告生成入口 -->
      <div class="card" style="display:flex; justify-content:space-between; align-items:center; gap:12px;">
        <div>
          <div style="font-size:15px; font-weight:800;">个人阶段身体报告</div>
          <div style="font-size:12px; color:var(--ink-2); margin-top:2px;">汇总 7 日饮食、训练履约与代谢趋势</div>
        </div>
        <button class="btn btn-dark btn-sm" style="flex-shrink:0;" onclick="App.openBodyReportModal()">生成报告</button>
      </div>

      <!-- 体重趋势折线图 -->
      <div class="card">
        <div class="card-head">
          <div>
            <div class="card-title">体重趋势</div>
            <div class="card-meta">本周期 ${delta <= 0 ? '下降' : '上升'} ${Math.abs(delta)} kg · 目标 ${p.targetWeight} kg</div>
          </div>
          <button class="btn btn-soft btn-xs" onclick="App.openWeightModal()">${SVG.plus} 记录</button>
        </div>
        <div style="background:#FAFBFD; border:1px solid var(--line); border-radius:12px; padding:8px 6px 4px;">
          ${renderWeightLineSvg(hist, p.targetWeight)}
        </div>
      </div>

      <!-- 核心代谢与体成分 -->
      <div class="card">
        <div class="card-head">
          <div class="card-title">体成分与代谢基线</div>
          <span class="tag" style="background:${base.bmiColor}18; color:${base.bmiColor};">${base.bmiStatus}</span>
        </div>
        <div class="grid-2">
          <div class="stat-tile">
            <div class="stat-k">BMI</div>
            <div class="stat-v" style="color:${base.bmiColor}">${base.bmi}</div>
            <div class="stat-s">理想 ${base.idealMin}~${base.idealMax} kg</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">体脂率 / 腰围</div>
            <div class="stat-v">${p.bodyFat}%</div>
            <div class="stat-s">腰 ${p.waist}cm · 臀 ${p.hip}cm</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">BMR 基础代谢</div>
            <div class="stat-v">${base.bmr}</div>
            <div class="stat-s">饮食安全底线 ${base.safeMinKcal} kcal</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">TDEE 每日总耗</div>
            <div class="stat-v">${base.tdee}</div>
            <div class="stat-s">腰臀比 ${base.whr} (${base.whrRisk})</div>
          </div>
        </div>
      </div>

      <!-- 最近记录 -->
      <div class="card">
        <div class="card-head">
          <div class="card-title">近期测量日志</div>
          <span class="card-meta">最近 5 次</span>
        </div>
        ${hist.slice().reverse().slice(0, 5).map(r => `
          <div style="display:flex; justify-content:space-between; padding:8px 0; border-top:1px solid var(--line); font-size:12.5px;">
            <span style="color:var(--ink-2);">${r.date}</span>
            <strong>${r.weight} kg</strong>
            <span style="color:var(--ink-3);">体脂 ${r.bodyFat}%</span>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderProfileEditor() {
    const p = state.profile;
    return `
      <div class="card">
        <div class="card-head">
          <div class="card-title">${p.name} 的生理档案</div>
          <span class="card-meta">保存后重算全站 7 日预算</span>
        </div>
        <div class="grid-2">
          <div class="field">
            <div class="field-lbl"><span>性别</span></div>
            <select class="input" id="pf_gender">
              <option value="female" ${p.gender === 'female' ? 'selected' : ''}>女性</option>
              <option value="male" ${p.gender === 'male' ? 'selected' : ''}>男性</option>
            </select>
          </div>
          <div class="field">
            <div class="field-lbl"><span>年龄</span></div>
            <input type="number" class="input" id="pf_age" value="${p.age}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>身高 (cm)</span></div>
            <input type="number" class="input" id="pf_height" value="${p.height}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>体重 (kg)</span></div>
            <input type="number" step="0.1" class="input" id="pf_weight" value="${p.weight}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>目标体重 (kg)</span></div>
            <input type="number" step="0.1" class="input" id="pf_target" value="${p.targetWeight}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>体脂率 (%)</span></div>
            <input type="number" step="0.1" class="input" id="pf_bf" value="${p.bodyFat}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>腰围 (cm)</span></div>
            <input type="number" class="input" id="pf_waist" value="${p.waist}" />
          </div>
          <div class="field">
            <div class="field-lbl"><span>日常活动量</span></div>
            <select class="input" id="pf_activity">
              <option value="1.2" ${p.activity === 1.2 ? 'selected' : ''}>久坐 (1.2)</option>
              <option value="1.375" ${p.activity === 1.375 ? 'selected' : ''}>轻度 (1.375)</option>
              <option value="1.55" ${p.activity === 1.55 ? 'selected' : ''}>中度 (1.55)</option>
              <option value="1.725" ${p.activity === 1.725 ? 'selected' : ''}>高频 (1.725)</option>
            </select>
          </div>
        </div>
        <button class="btn btn-primary btn-block" onclick="App.saveProfileForm()">保存并更新全站计算</button>
      </div>

      <div class="card">
        <div class="card-title" style="margin-bottom:8px;">微信生态联动</div>
        <div style="display:flex; justify-content:space-between; padding:8px 0; border-top:1px solid var(--line); font-size:12.5px;">
          <span style="color:var(--ink-2);">微信运动步数自动同步</span>
          <span class="tag tag-brand">已开启</span>
        </div>
        <div style="display:flex; justify-content:space-between; padding:8px 0; border-top:1px solid var(--line); font-size:12.5px;">
          <span style="color:var(--ink-2);">饮水与训练前温和提醒</span>
          <span class="tag tag-gray">按需订阅</span>
        </div>
      </div>
    `;
  }

  // ==================== SVG 图表 ====================
  function renderWeightLineSvg(hist, targetWeight) {
    if (!hist || hist.length < 2) return '<div style="padding:20px;text-align:center;font-size:12px;color:#9CA3AF;">暂无足够数据</div>';
    const w = 320, h = 142, padL = 32, padR = 14, padT = 14, padB = 24;
    const weights = hist.map(d => d.weight);
    const minVal = Math.min(...weights, targetWeight) - 0.8;
    const maxVal = Math.max(...weights) + 0.8;
    const span = Math.max(1, maxVal - minVal);
    const xAt = i => padL + (i / (hist.length - 1)) * (w - padL - padR);
    const yAt = v => padT + ((maxVal - v) / span) * (h - padT - padB);

    const pts = hist.map((d, i) => `${xAt(i).toFixed(1)},${yAt(d.weight).toFixed(1)}`).join(' ');
    const area = `${xAt(0).toFixed(1)},${h - padB} ${pts} ${xAt(hist.length - 1).toFixed(1)},${h - padB}`;
    const targetY = yAt(targetWeight).toFixed(1);

    return `
      <svg viewBox="0 0 ${w} ${h}" width="100%" style="display:block;">
        <defs>
          <linearGradient id="wg" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#0D9488" stop-opacity="0.22"/>
            <stop offset="100%" stop-color="#0D9488" stop-opacity="0"/>
          </linearGradient>
        </defs>
        ${targetY >= padT && targetY <= h - padB ? `
          <line x1="${padL}" y1="${targetY}" x2="${w - padR}" y2="${targetY}" stroke="#2563EB" stroke-width="1" stroke-dasharray="4 3" opacity="0.65"/>
          <text x="${w - padR}" y="${targetY - 4}" text-anchor="end" font-size="9.5" fill="#2563EB" font-weight="600">目标 ${targetWeight}</text>
        ` : ''}
        <text x="${padL - 5}" y="${padT + 4}" text-anchor="end" font-size="9.5" fill="#9CA3AF">${maxVal.toFixed(1)}</text>
        <text x="${padL - 5}" y="${h - padB}" text-anchor="end" font-size="9.5" fill="#9CA3AF">${minVal.toFixed(1)}</text>
        <polygon points="${area}" fill="url(#wg)"/>
        <polyline points="${pts}" fill="none" stroke="#0D9488" stroke-width="2.4" stroke-linejoin="round" stroke-linecap="round"/>
        ${hist.map((d, i) => `
          <circle cx="${xAt(i).toFixed(1)}" cy="${yAt(d.weight).toFixed(1)}" r="${i === hist.length - 1 ? 3.8 : 2.5}" fill="#fff" stroke="#0D9488" stroke-width="2"/>
          ${(i === 0 || i === hist.length - 1 || i === Math.floor(hist.length / 2))
            ? `<text x="${xAt(i).toFixed(1)}" y="${h - 7}" text-anchor="middle" font-size="9.5" fill="#6B7280">${d.date}</text>`
            : ''}
        `).join('')}
      </svg>
    `;
  }

  function renderRadarSvg(radar) {
    const cx = 115, cy = 102, r = 64;
    const n = radar.length;
    const pt = (i, k) => {
      const a = -Math.PI / 2 + (i * 2 * Math.PI) / n;
      return [cx + Math.cos(a) * r * k, cy + Math.sin(a) * r * k];
    };
    const grids = [0.33, 0.66, 1].map(lv =>
      `<polygon points="${radar.map((_, i) => pt(i, lv).map(v => v.toFixed(1)).join(',')).join(' ')}" fill="none" stroke="#DCE0E6" stroke-width="1"/>`
    ).join('');
    const dataPoly = radar.map((d, i) => pt(i, Math.max(0.15, d.value / 100)).map(v => v.toFixed(1)).join(',')).join(' ');
    return `
      <svg viewBox="0 0 230 202" width="100%" style="max-width:240px; margin:0 auto; display:block;">
        ${grids}
        ${radar.map((_, i) => {
          const [x, y] = pt(i, 1);
          return `<line x1="${cx}" y1="${cy}" x2="${x.toFixed(1)}" y2="${y.toFixed(1)}" stroke="#ECEEF2"/>`;
        }).join('')}
        <polygon points="${dataPoly}" fill="rgba(13, 148, 136, 0.2)" stroke="#0D9488" stroke-width="2"/>
        ${radar.map((d, i) => {
          const [x, y] = pt(i, Math.max(0.15, d.value / 100));
          const [lx, ly] = pt(i, 1.26);
          return `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="3" fill="#0D9488"/>
            <text x="${lx.toFixed(1)}" y="${(ly + 3).toFixed(1)}" text-anchor="middle" font-size="10.5" font-weight="600" fill="#374151">${d.label} ${d.value}</text>`;
        }).join('')}
      </svg>
    `;
  }

  // ==================== 抽屉弹窗 ====================

  function openPlanDetailModal(planId) {
    const p = getPlanById(planId);
    const strat = DIET_STRATEGIES[p.dietStrategy];
    const html = `
      <div style="font-size:12.5px; color:var(--ink-2); line-height:1.55; margin-bottom:12px;">${p.summary}</div>

      <div class="card card-tight" style="background:var(--bg-subtle); border:none;">
        <div style="font-size:12.5px; font-weight:700; margin-bottom:6px;">配套饮食框架 · ${strat.name}</div>
        <div style="font-size:12px; color:var(--ink-2); line-height:1.5;">${strat.summary}。系统将按您的体重自动换算周一至周日每日热量、碳蛋脂比例与不重样参考餐单。</div>
      </div>

      <div style="font-size:12.5px; font-weight:700; margin:12px 0 6px;">4 周进阶节奏</div>
      ${p.phases.map(ph => `
        <div style="display:flex; gap:10px; padding:7px 0; border-top:1px solid var(--line); font-size:12px;">
          <span class="tag tag-brand" style="height:fit-content;">第${ph.week}周</span>
          <div>
            <div style="font-weight:700; color:var(--ink-1);">${ph.title}</div>
            <div style="color:var(--ink-2); margin-top:1px;">${ph.desc}</div>
          </div>
        </div>
      `).join('')}

      <div style="font-size:12.5px; font-weight:700; margin:12px 0 6px;">每周 7 日执行蓝图（练 + 吃）</div>
      ${p.schedule.map((wtId, i) => {
        const wt = WORKOUT_LIBRARY[wtId];
        const t = FitEngine.calcDayTargets(state.profile, p, i);
        return `
          <div style="display:flex; justify-content:space-between; align-items:center; padding:8px 0; border-top:1px solid var(--line); font-size:12px;">
            <div>
              <strong>${WEEK_DATES[i].wk}</strong>
              <span style="margin-left:6px; color:var(--ink-1); font-weight:600;">${wt.label}</span>
              <span style="color:var(--ink-3); margin-left:4px;">${wt.durationMin > 0 ? `${wt.durationMin}分` : ''}</span>
            </div>
            <div style="text-align:right; color:var(--ink-2);">
              <span>${t.targetKcal} kcal</span>
              <span style="font-size:11px; color:var(--ink-3); margin-left:4px;">${t.isTrainingDay ? '训练日' : '休息日'}</span>
            </div>
          </div>
        `;
      }).join('')}

      <button class="btn btn-primary btn-block" style="margin-top:14px;" onclick="App.activateBuiltinPlan('${p.id}'); App.closeModal();">启用该方案并生成本周餐单</button>
    `;
    openSheet(p.name, html, true);
  }

  function renderFoodPickerList(dayIdx, slotId, cat, query) {
    const filtered = FOOD_DB.filter(f => {
      const catOk = cat === 'all' || f.category === cat;
      const qOk = !query || f.name.includes(query) || f.tags.some(t => t.includes(query));
      return catOk && qOk;
    });
    if (filtered.length === 0) return '<div style="text-align:center; padding:24px; color:var(--ink-3); font-size:12.5px;">未找到匹配食材</div>';
    return filtered.map(f => `
      <div style="display:flex; justify-content:space-between; align-items:center; gap:10px; padding:8px 10px; border:1px solid var(--line); border-radius:12px; background:#fff;">
        <div style="display:flex; align-items:center; gap:10px; min-width:0;">
          ${foodThumb(f.id, 'food-thumb food-thumb-lg')}
          <div style="min-width:0;">
            <div style="font-size:13px; font-weight:700;">${f.name} ${f.warningTag ? '<span class="tag tag-red" style="font-size:10px;">预警</span>' : ''}</div>
            <div style="font-size:11px; color:var(--ink-3); margin-top:2px;">100g: ${f.kcal} kcal · 蛋${f.protein} · 碳${f.carbs} · 脂${f.fat} (${f.handDesc})</div>
          </div>
        </div>
        <button class="btn btn-soft btn-xs" style="flex-shrink:0;" onclick="App.addFoodToMeal(${dayIdx}, '${slotId}', '${f.id}', ${f.defaultGrams})">+${f.defaultGrams}g</button>
      </div>
    `).join('');
  }

  function openAddFoodModal(dayIdx, slotId) {
    pickerState = { dayIdx, slotId, cat: 'all', query: '' };
    const slot = MEAL_SLOTS.find(s => s.id === slotId);
    const cats = [
      { id: 'all', l: '全部' }, { id: 'carb', l: '主食' }, { id: 'protein', l: '蛋白' },
      { id: 'veggie', l: '蔬果' }, { id: 'fat', l: '油脂' }, { id: 'dining', l: '外食/放纵' }
    ];
    const html = `
      <input class="input" placeholder="搜索食材（鸡胸肉、虾、奶茶、麻辣烫...）" oninput="App.filterFoodPicker(null, this.value)" style="margin-bottom:9px;" />
      <div class="chips" id="foodCatChips" style="margin-bottom:10px;">
        ${cats.map(c => `<button class="chip ${c.id === 'all' ? 'on' : ''}" data-cat="${c.id}" onclick="App.filterFoodPicker('${c.id}', null)">${c.l}</button>`).join('')}
      </div>
      <div id="addFoodList" style="display:flex; flex-direction:column; gap:7px;">
        ${renderFoodPickerList(dayIdx, slotId, 'all', '')}
      </div>
    `;
    openSheet(`添加到 ${WEEK_DATES[dayIdx].wk}${slot.name}`, html);
  }

  function filterFoodPicker(cat, query) {
    if (cat !== null) {
      pickerState.cat = cat;
      document.querySelectorAll('#foodCatChips .chip').forEach(b => b.classList.toggle('on', b.dataset.cat === cat));
    }
    if (query !== null) pickerState.query = query.trim();
    const el = document.getElementById('addFoodList');
    if (el) el.innerHTML = renderFoodPickerList(pickerState.dayIdx, pickerState.slotId, pickerState.cat, pickerState.query);
  }

  function openSmartSwapModal(dayIdx, slotId, itemIdx) {
    const item = state.weekMeals[dayIdx]?.[slotId]?.[itemIdx];
    if (!item) return;
    const food = FOOD_MAP[item.foodId];
    const swaps = FitEngine.findSmartSwaps(food, item.grams, FOOD_DB);
    const curM = FitEngine.calcItemMacros(food, item.grams);
    const html = `
      <div style="display:flex; align-items:center; gap:10px; padding:10px; background:var(--bg-subtle); border-radius:12px; margin-bottom:11px;">
        ${foodThumb(food.id, 'food-thumb food-thumb-lg')}
        <div style="font-size:12px; color:var(--ink-2); line-height:1.45;">
          替换 <strong style="color:var(--ink-1);">${food.name} ${item.grams}g (${curM.kcal} kcal)</strong><br/>系统已按等值营养自动换算克重
        </div>
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${swaps.map(sw => `
          <div style="display:flex; justify-content:space-between; align-items:center; gap:10px; padding:9px 10px; border:1px solid var(--line); border-radius:12px;">
            <div style="display:flex; align-items:center; gap:10px; min-width:0;">
              ${foodThumb(sw.food.id)}
              <div>
                <div style="font-size:13.5px; font-weight:700;">${sw.food.name} <span class="tag tag-brand">${sw.grams}g</span></div>
                <div style="font-size:11px; color:var(--ink-3); margin-top:2px;">${sw.macros.kcal} kcal (${sw.kcalDiff >= 0 ? '+' : ''}${sw.kcalDiff}) · 蛋白 ${sw.macros.protein}g</div>
              </div>
            </div>
            <button class="btn btn-primary btn-xs" style="flex-shrink:0;" onclick="App.applySmartSwap(${dayIdx}, '${slotId}', ${itemIdx}, '${sw.food.id}', ${sw.grams})">替换</button>
          </div>
        `).join('')}
      </div>
    `;
    openSheet('等值换菜', html);
  }

  function openCopyDayModal() {
    const src = WEEK_DATES[selectedDayIdx];
    const html = `
      <div style="font-size:12.5px; color:var(--ink-2); margin-bottom:12px;">
        将 <strong>${src.wk} (${src.date})</strong> 的全天搭配复制到本周其他日期，减少重复记录：
      </div>
      <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px;">
        ${WEEK_DATES.filter(d => d.idx !== selectedDayIdx).map(d => `
          <button class="btn btn-outline btn-sm" onclick="App.copyMealsToDay(${selectedDayIdx}, ${d.idx})">
            复制到 ${d.wk} (${d.date})
          </button>
        `).join('')}
      </div>
      <button class="btn btn-ghost btn-block btn-sm" style="margin-top:12px;" onclick="App.resetDayToPlanDefault(${selectedDayIdx})">
        恢复${src.wk}为当前方案默认推荐餐
      </button>
    `;
    openSheet('跨日复制与重置', html);
  }

  function openWeeklyPrepModal() {
    const groups = FitEngine.calcWeeklyPrepSummary(state.weekMeals, FOOD_MAP);
    const meta = [
      { k: 'protein', title: '蛋白质食材' },
      { k: 'carb', title: '主食碳水' },
      { k: 'veggie', title: '蔬菜水果' },
      { k: 'fat', title: '健康油脂' }
    ];
    const html = `
      <div style="font-size:12px; color:var(--ink-2); margin-bottom:11px;">
        根据您本周 7 天已规划的餐单自动汇总，方便周末一次采购备餐：
      </div>
      ${meta.map(g => {
        const list = groups[g.k] || [];
        if (!list.length) return '';
        return `
          <div style="margin-bottom:12px;">
            <div style="font-size:12px; font-weight:700; color:var(--ink-2); margin-bottom:5px;">${g.title}</div>
            <div style="border:1px solid var(--line); border-radius:12px; padding:2px 11px;">
              ${list.map((it, idx) => `
                <div style="display:flex; justify-content:space-between; align-items:center; padding:8px 0; ${idx > 0 ? 'border-top:1px solid var(--line);' : ''} font-size:12.5px;">
                  <div style="display:flex; align-items:center; gap:9px;">
                    ${foodThumb(it.food.id, 'food-thumb food-thumb-sm')}
                    <span>${it.food.name} <span style="color:var(--ink-3); font-size:11px;">(${it.times}餐)</span></span>
                  </div>
                  <strong>${it.totalGrams >= 1000 ? (it.totalGrams / 1000).toFixed(2) + ' kg' : it.totalGrams + ' g'}</strong>
                </div>
              `).join('')}
            </div>
          </div>
        `;
      }).join('')}
    `;
    openSheet('本周 7 日备餐采购清单', html);
  }

  function openInspirationModal() {
    const dMeta = WEEK_DATES[selectedDayIdx];
    const html = `
      <div style="font-size:12px; color:var(--ink-2); margin-bottom:10px;">一键填入 ${dMeta.wk} 对应餐次，随时可继续微调：</div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${MEAL_INSPIRATIONS.map(tpl => {
          const slot = MEAL_SLOTS.find(s => s.id === tpl.slot);
          const kcal = tpl.items.reduce((s, it) => s + FitEngine.calcItemMacros(FOOD_MAP[it.foodId], it.grams).kcal, 0);
          return `
            <div style="border:1px solid var(--line); border-radius:13px; padding:11px;">
              <div style="display:flex; justify-content:space-between; align-items:center;">
                <span class="tag tag-gray">${tpl.scene}</span>
                <span style="font-size:12px; font-weight:700; color:var(--brand-dark);">${slot.name} · ${kcal} kcal</span>
              </div>
              <div style="font-size:13.5px; font-weight:700; margin:5px 0 3px;">${tpl.title}</div>
              <div class="tpl-gallery">
                ${tpl.items.map(it => `
                  <div class="tpl-gallery-item">
                    <img src="assets/foods/${it.foodId}.jpg" alt="${FOOD_MAP[it.foodId].name}" />
                    <span>${FOOD_MAP[it.foodId].name}</span>
                  </div>
                `).join('')}
              </div>
              <button class="btn btn-soft btn-xs btn-block" onclick="App.applyInspiration(${selectedDayIdx}, '${tpl.id}')">填入${dMeta.wk}${slot.name}</button>
            </div>
          `;
        }).join('')}
      </div>
    `;
    openSheet('场景灵感换餐', html);
  }

  function openEatingOutModal() {
    const html = EATING_OUT_GUIDE.map(g => `
      <div class="card card-tight" style="background:#FAFBFD;">
        <div style="font-size:13.5px; font-weight:700; margin-bottom:7px;">${g.scene}</div>
        <div style="font-size:12px; margin-bottom:4px; line-height:1.45;"><strong style="color:var(--brand-dark);">优选：</strong>${g.green}</div>
        <div style="font-size:12px; margin-bottom:4px; line-height:1.45;"><strong style="color:var(--amber);">控量：</strong>${g.yellow}</div>
        <div style="font-size:12px; line-height:1.45;"><strong style="color:var(--red);">避坑：</strong>${g.red}</div>
      </div>
    `).join('');
    openSheet('外食与聚餐点单指南', html);
  }

  function renderRescueInner(excess) {
    const r = FitEngine.calcCheatMealRescue(excess);
    return `
      <div class="guard-row green" style="margin-bottom:10px;">
        <div>
          <div class="guard-t">无需焦虑或次日绝食</div>
          <div class="guard-d">${r.reassurance}</div>
        </div>
      </div>
      <div class="card card-tight" style="background:#FAFBFD;">
        <div style="font-size:13px; font-weight:700; margin-bottom:8px;">48 小时无痛对冲步骤</div>
        ${r.steps.map((s, i) => `
          <div style="display:flex; gap:8px; font-size:12px; color:var(--ink-2); margin-bottom:7px; line-height:1.5;">
            <strong style="color:var(--brand-dark);">0${i + 1}</strong><span>${s}</span>
          </div>
        `).join('')}
      </div>
    `;
  }

  function openCheatRescueModal(initial = 500) {
    const html = `
      <div class="field">
        <div class="field-lbl"><span>估算本次超出热量</span><strong id="rescueLbl">+${initial} kcal</strong></div>
        <input type="range" min="200" max="1500" step="50" value="${initial}" oninput="App.updateCheatRescue(parseInt(this.value))" />
      </div>
      <div id="rescueInner">${renderRescueInner(initial)}</div>
      <button class="btn btn-primary btn-block" onclick="App.closeModal(); App.showToast('已记录48小时对冲建议');">采纳对冲方案</button>
    `;
    openSheet('大餐超标对冲', html);
  }

  function openWeightModal() {
    const p = state.profile;
    const html = `
      <div class="field"><div class="field-lbl"><span>今日体重 (kg)</span></div><input type="number" step="0.1" class="input" id="log_weight" value="${p.weight}" /></div>
      <div class="field"><div class="field-lbl"><span>体脂率 (%)</span></div><input type="number" step="0.1" class="input" id="log_bf" value="${p.bodyFat}" /></div>
      <div class="field"><div class="field-lbl"><span>腰围 (cm)</span></div><input type="number" step="0.5" class="input" id="log_waist" value="${p.waist}" /></div>
      <button class="btn btn-primary btn-block" onclick="App.submitWeightLog()">保存记录</button>
    `;
    openSheet('记录身体数据', html);
  }

  function openBodyReportModal() {
    const activePlan = getActivePlan();
    const r = FitEngine.generateBodyReport(state, activePlan, FOOD_MAP);
    const p = state.profile;

    const html = `
      <div class="card" style="background:var(--ink-1); color:#fff; border:none;">
        <div style="display:flex; justify-content:space-between; align-items:flex-end;">
          <div>
            <div style="font-size:11px; opacity:0.7;">轻塑 FitCraft · 周期评估报告 (${r.generatedAt})</div>
            <div style="font-size:17px; font-weight:800; margin-top:3px;">${p.name} · ${activePlan.name}</div>
            <div style="font-size:11.5px; opacity:0.8; margin-top:4px;">连续打卡 ${r.streakDays} 天 · 本周训练 ${r.doneCount}/${r.plannedTrainDays} 次</div>
          </div>
          <div style="text-align:right;">
            <div style="font-size:34px; font-weight:800; line-height:1; color:#5EEAD4;">${r.overallScore}</div>
            <div style="font-size:10.5px; opacity:0.75; margin-top:2px;">综合评分</div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-title" style="margin-bottom:9px;">阶段核心数据</div>
        <div class="grid-2">
          <div class="stat-tile">
            <div class="stat-k">周期体重变化</div>
            <div class="stat-v" style="color:${r.weightDelta <= 0 ? 'var(--brand-dark)' : 'var(--blue)'}">${r.weightDelta > 0 ? '+' : ''}${r.weightDelta} kg</div>
            <div class="stat-s">当前 ${p.weight} kg</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">体脂率变化</div>
            <div class="stat-v">${r.bfDelta > 0 ? '+' : ''}${r.bfDelta}%</div>
            <div class="stat-s">${r.musclePreservation}</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">BMR / TDEE</div>
            <div class="stat-v">${r.meta.bmr} / ${r.meta.tdee}</div>
            <div class="stat-s">BMI ${r.meta.bmi} (${r.meta.bmiStatus})</div>
          </div>
          <div class="stat-tile">
            <div class="stat-k">腰臀比</div>
            <div class="stat-v">${r.meta.whr}</div>
            <div class="stat-s">内脏脂肪风险：${r.meta.whrRisk}</div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-title" style="margin-bottom:6px;">五维评估雷达</div>
        ${renderRadarSvg(r.radar)}
      </div>

      <div class="card">
        <div class="card-title" style="margin-bottom:8px;">下阶段调整建议</div>
        ${r.plateauDetected ? '<div class="guard-row amber"><div class="guard-t">检测到短期平台期：建议本周安排 1 天平热量高碳回碳日</div></div>' : ''}
        ${r.prescriptions.map((txt, i) => `
          <div style="font-size:12px; color:var(--ink-2); line-height:1.55; padding:7px 0; ${i > 0 ? 'border-top:1px solid var(--line);' : ''}">
            <strong style="color:var(--ink-1); margin-right:5px;">0${i + 1}</strong>${txt}
          </div>
        `).join('')}
      </div>

      <div class="grid-2">
        <button class="btn btn-outline btn-sm" onclick="App.copyReportSummary()">${SVG.copy} 复制摘要</button>
        <button class="btn btn-primary btn-sm" onclick="window.print()">导出 / 打印</button>
      </div>
    `;
    openSheet('个人身体报告', html, true);
  }

  function openWorkoutPlayer(dayIdx) {
    const ctx = getDayContext(dayIdx);
    const w = (dayIdx === TODAY_INDEX && (state.readiness === 'tired' || state.readiness === 'period'))
      ? WORKOUT_LIBRARY.stretch
      : ctx.targets.workout;

    workoutState = {
      dayIdx,
      title: w.label,
      kcal: w.kcal,
      exercises: w.exercises.map(ex => ({ ...ex, done: false })),
      seconds: 0,
      restLeft: 0
    };

    const renderPlayer = () => {
      const done = workoutState.exercises.filter(e => e.done).length;
      const mm = String(Math.floor(workoutState.seconds / 60)).padStart(2, '0');
      const ss = String(workoutState.seconds % 60).padStart(2, '0');
      const html = `
        <div class="card" style="background:var(--ink-1); color:#fff; border:none; text-align:center;">
          <div style="font-size:12px; opacity:0.75;">${WEEK_DATES[dayIdx].wk} · ${workoutState.title}</div>
          <div style="font-size:34px; font-weight:800; letter-spacing:1px; margin:5px 0;" id="wkClock">${mm}:${ss}</div>
          <div style="font-size:11.5px; opacity:0.8;">进度 ${done}/${workoutState.exercises.length} · 预计 ${workoutState.kcal} kcal</div>
          ${workoutState.restLeft > 0 ? `<div style="margin-top:8px; font-size:12px; color:#5EEAD4; font-weight:700;">组间休息倒计时 ${workoutState.restLeft}s</div>` : ''}
        </div>

        <div style="display:flex; flex-direction:column; gap:7px; margin-bottom:13px;">
          ${workoutState.exercises.map((ex, i) => `
            <div onclick="App.toggleExerciseDone(${i})" style="display:flex; justify-content:space-between; align-items:center; padding:10px 12px; border-radius:12px; border:1px solid ${ex.done ? 'var(--brand-border)' : 'var(--line)'}; background:${ex.done ? 'var(--brand-soft)' : '#fff'}; cursor:pointer;">
              <div style="display:flex; align-items:center; gap:9px;">
                <span style="width:20px; height:20px; border-radius:50%; background:${ex.done ? 'var(--brand)' : '#E5E7EB'}; color:#fff; display:flex; align-items:center; justify-content:center; font-size:11px; font-weight:700;">${ex.done ? SVG.check : i + 1}</span>
                <div>
                  <div style="font-size:13px; font-weight:600; ${ex.done ? 'text-decoration:line-through; color:var(--ink-3);' : ''}">${ex.name}</div>
                  <div style="font-size:11px; color:var(--ink-3);">${ex.muscle}${ex.rest > 0 ? ` · 休 ${ex.rest}s` : ''}</div>
                </div>
              </div>
              <span style="font-size:12px; font-weight:700; color:var(--ink-2);">${ex.sets} × ${ex.reps}</span>
            </div>
          `).join('')}
        </div>

        <button class="btn btn-primary btn-block" onclick="App.finishWorkout(${dayIdx})">完成训练并同步消耗 (+${workoutState.kcal} kcal)</button>
      `;
      openSheet('训练跟练', html, true);
    };

    renderPlayer();
    workoutTimer = setInterval(() => {
      if (!workoutState) return;
      workoutState.seconds++;
      if (workoutState.restLeft > 0) workoutState.restLeft--;
      const el = document.getElementById('wkClock');
      if (el) el.textContent = `${String(Math.floor(workoutState.seconds / 60)).padStart(2, '0')}:${String(workoutState.seconds % 60).padStart(2, '0')}`;
    }, 1000);
    openWorkoutPlayer._rerender = renderPlayer;
  }

  // ==================== 路由与渲染 ====================
  function switchTab(tab) {
    activeTab = tab;
    document.getElementById('navTitle').textContent = TAB_TITLES[tab] || '轻塑';
    document.querySelectorAll('.tab-btn').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
    render();
    document.getElementById('appViewport').scrollTop = 0;
  }

  function renderPersonaBar() {
    const bar = document.getElementById('personaBar');
    if (!bar) return;
    bar.innerHTML = Object.entries(PERSONA_PRESETS).map(([k, p]) =>
      `<button class="proto-pill ${activePersonaKey === k ? 'active' : ''}" onclick="App.loadPersona('${k}')">${p.label}</button>`
    ).join('');
  }

  function render() {
    const vp = document.getElementById('appViewport');
    if (activeTab === 'today') vp.innerHTML = renderToday();
    else if (activeTab === 'diet') vp.innerHTML = renderDiet();
    else if (activeTab === 'plan') vp.innerHTML = renderPlan();
    else if (activeTab === 'body') vp.innerHTML = renderBody();
    renderPersonaBar();
    saveState();
  }

  function loadPersona(key) {
    activePersonaKey = key;
    state = createStateFromPersona(key);
    selectedDayIdx = TODAY_INDEX;
    closeModal();
    render();
    showToast(`已切换：${state.profile.name}`);
  }

  function runScenario(type) {
    if (!type) return;
    closeModal();
    if (type === 'starve') {
      state.weekMeals[selectedDayIdx] = {
        breakfast: [{ foodId: 'boiled_egg', grams: 50 }, { foodId: 'black_coffee', grams: 350 }],
        lunch: [{ foodId: 'broccoli', grams: 150 }, { foodId: 'chicken_breast', grams: 80 }],
        dinner: [{ foodId: 'cucumber', grams: 150 }],
        snack: []
      };
      switchTab('diet');
      showToast('已模拟极端节食，红灯把关已触发');
    } else if (type === 'cheat') {
      state.weekMeals[selectedDayIdx].snack = [{ foodId: 'milk_tea', grams: 500 }, { foodId: 'fried_chicken', grams: 180 }];
      switchTab('diet');
      showToast('已添加奶茶+炸鸡，可点「对冲微调」');
    } else if (type === 'bad_plan') {
      if (!state.profile.injuries.includes('knee')) state.profile.injuries.push('knee');
      state.customPlan = {
        ...state.customPlan,
        goal: 'fat_loss',
        dietStrategy: 'carb_cycle',
        weeklyRate: 1.4,
        deficit: 950,
        durationMin: 110,
        schedule: ['lower', 'lower', 'hiit', 'upper', 'hiit', 'lower', 'hiit']
      };
      planSubTab = 'custom';
      switchTab('plan');
      showToast('已触发多项方案安全拦截');
    } else if (type === 'report') {
      switchTab('body');
      openBodyReportModal();
    }
  }

  function init() {
    loadState();
    document.querySelectorAll('.tab-btn').forEach(b => b.addEventListener('click', () => switchTab(b.dataset.tab)));
    render();
  }

  return {
    init, switchTab, closeModal, showToast, loadPersona, runScenario,
    resetData() {
      state = createStateFromPersona(activePersonaKey);
      selectedDayIdx = TODAY_INDEX;
      closeModal();
      render();
      showToast('已重置当前演示数据');
    },
    selectDay(idx) {
      selectedDayIdx = idx;
      render();
    },
    goToDietDay(idx) {
      selectedDayIdx = idx;
      switchTab('diet');
    },
    goToPlanDay(idx) {
      selectedDayIdx = idx;
      planSubTab = 'execute';
      switchTab('plan');
    },
    setReadiness(mode) {
      state.readiness = mode;
      render();
      showToast('今日状态已更新');
    },
    addWater(ml) {
      state.waterMl += ml;
      render();
      showToast(`饮水 +${ml}ml`);
    },
    togglePortionMode() {
      portionMode = portionMode === 'grams' ? 'hand' : 'grams';
      render();
    },
    openAddFoodModal, filterFoodPicker,
    addFoodToMeal(dayIdx, slotId, foodId, grams) {
      state.weekMeals[dayIdx][slotId].push({ foodId, grams });
      closeModal();
      render();
      showToast(`已添加 ${FOOD_MAP[foodId].name}`);
    },
    adjustFoodGrams(dayIdx, slotId, idx, delta) {
      const it = state.weekMeals[dayIdx]?.[slotId]?.[idx];
      if (!it) return;
      it.grams = Math.max(20, Math.min(600, it.grams + delta));
      render();
    },
    removeFood(dayIdx, slotId, idx) {
      state.weekMeals[dayIdx][slotId].splice(idx, 1);
      render();
    },
    openSmartSwapModal,
    applySmartSwap(dayIdx, slotId, idx, newFoodId, newGrams) {
      state.weekMeals[dayIdx][slotId][idx] = { foodId: newFoodId, grams: newGrams };
      closeModal();
      render();
      showToast(`已替换为 ${FOOD_MAP[newFoodId].name} ${newGrams}g`);
    },
    applyDietFix(dayIdx, alertIdx) {
      const { diet } = getDayContext(dayIdx);
      const a = diet.alerts[alertIdx];
      if (!a || !a.fixAction) return;
      const act = a.fixAction;
      if (act.type === 'add_food') {
        state.weekMeals[dayIdx][act.slot].push({ foodId: act.foodId, grams: act.grams });
        render();
        showToast(`已补足 ${FOOD_MAP[act.foodId].name}`);
      } else if (act.type === 'add_bundle') {
        act.items.forEach(it => state.weekMeals[dayIdx][act.slot].push({ ...it }));
        render();
        showToast('已补足均衡加餐');
      } else if (act.type === 'open_rescue') {
        openCheatRescueModal(act.excess);
      }
    },
    openCopyDayModal,
    copyMealsToDay(fromIdx, toIdx) {
      state.weekMeals[toIdx] = JSON.parse(JSON.stringify(state.weekMeals[fromIdx]));
      closeModal();
      selectedDayIdx = toIdx;
      render();
      showToast(`已复制到 ${WEEK_DATES[toIdx].wk}`);
    },
    resetDayToPlanDefault(dayIdx) {
      const fresh = FitEngine.buildWeekMealsForPlan(getActivePlan(), state.profile, FOOD_MAP);
      state.weekMeals[dayIdx] = fresh[dayIdx];
      closeModal();
      render();
      showToast(`已恢复 ${WEEK_DATES[dayIdx].wk} 方案默认餐单`);
    },
    openWeeklyPrepModal,
    openInspirationModal,
    applyInspiration(dayIdx, tplId) {
      const tpl = MEAL_INSPIRATIONS.find(t => t.id === tplId);
      if (!tpl) return;
      state.weekMeals[dayIdx][tpl.slot] = tpl.items.map(it => ({ ...it }));
      closeModal();
      render();
      showToast(`已填入：${tpl.title}`);
    },
    openEatingOutModal,
    openCheatRescueModal,
    updateCheatRescue(val) {
      const l = document.getElementById('rescueLbl');
      const inn = document.getElementById('rescueInner');
      if (l) l.textContent = `+${val} kcal`;
      if (inn) inn.innerHTML = renderRescueInner(val);
    },
    setPlanSubTab(t) { planSubTab = t; render(); },
    setBodySubTab(t) { bodySubTab = t; render(); },
    openPlanDetailModal,
    activateBuiltinPlan(planId) {
      const p = getPlanById(planId);
      const base = FitEngine.calcBaseMetabolism(state.profile);
      if (base.bmi < 18.5 && p.goal === 'fat_loss') {
        showToast('BMI 偏瘦，系统已拦截减脂方案');
        return;
      }
      state.activePlanId = planId;
      state.customPlanActive = false;
      state.weekMeals = FitEngine.buildWeekMealsForPlan(p, state.profile, FOOD_MAP);
      planSubTab = 'execute';
      render();
      showToast(`已启用「${p.name}」并同步 7 日餐单`);
    },
    updateCustomField(field, val) {
      state.customPlan[field] = val;
      render();
    },
    cycleCustomDay(idx) {
      const ids = WORKOUT_TYPE_LIST.map(d => d.id);
      const cur = state.customPlan.schedule[idx];
      state.customPlan.schedule[idx] = ids[(ids.indexOf(cur) + 1) % ids.length];
      render();
    },
    toggleInjury(tag) {
      const list = state.profile.injuries || [];
      state.profile.injuries = list.includes(tag) ? list.filter(t => t !== tag) : [...list, tag];
      render();
    },
    autoFixCustomPlan() {
      const check = FitEngine.validateCustomPlan(state.customPlan, state.profile);
      state.customPlan = check.autoFix;
      render();
      showToast('已一键修正全部把关风险项');
    },
    activateCustomPlan() {
      const check = FitEngine.validateCustomPlan(state.customPlan, state.profile);
      if (check.status === 'blocked') return;
      state.customPlanActive = true;
      state.weekMeals = FitEngine.buildWeekMealsForPlan(state.customPlan, state.profile, FOOD_MAP);
      planSubTab = 'execute';
      render();
      showToast('自定义方案已启用，7 日练吃计划已同步');
    },
    toggleWorkoutDayDone(dayIdx) {
      const list = state.completedWorkoutDays || [];
      if (list.includes(dayIdx)) {
        state.completedWorkoutDays = list.filter(i => i !== dayIdx);
        showToast('已取消打卡');
      } else {
        state.completedWorkoutDays = [...list, dayIdx];
        showToast('已打卡并同步消耗');
      }
      render();
    },
    openWorkoutPlayer,
    toggleExerciseDone(i) {
      if (!workoutState) return;
      const ex = workoutState.exercises[i];
      ex.done = !ex.done;
      if (ex.done && ex.rest > 0) workoutState.restLeft = ex.rest;
      openWorkoutPlayer._rerender();
    },
    finishWorkout(dayIdx) {
      if (!(state.completedWorkoutDays || []).includes(dayIdx)) {
        state.completedWorkoutDays = [...(state.completedWorkoutDays || []), dayIdx];
      }
      closeModal();
      render();
      showToast('训练完成，已同步热量消耗');
    },
    openWeightModal,
    submitWeightLog() {
      const w = parseFloat(document.getElementById('log_weight').value);
      const bf = parseFloat(document.getElementById('log_bf').value);
      const waist = parseFloat(document.getElementById('log_waist').value);
      if (!w || w < 30 || w > 250) { showToast('请输入有效体重'); return; }
      state.profile.weight = w;
      if (bf) state.profile.bodyFat = bf;
      if (waist) state.profile.waist = waist;
      const todayStr = '12-05';
      const last = state.weightHistory[state.weightHistory.length - 1];
      if (last && last.date === todayStr) { last.weight = w; if (bf) last.bodyFat = bf; }
      else state.weightHistory.push({ date: todayStr, weight: w, bodyFat: bf || state.profile.bodyFat });
      closeModal();
      render();
      showToast(`已记录体重 ${w} kg`);
    },
    openBodyReportModal,
    copyReportSummary() {
      const r = FitEngine.generateBodyReport(state, getActivePlan(), FOOD_MAP);
      const txt = `【轻塑 FitCraft 个人身体报告】综合评分 ${r.overallScore}分 | 当前体重 ${state.profile.weight}kg (${r.weightDelta}kg) | 体脂 ${state.profile.bodyFat}% | BMI ${r.meta.bmi} | BMR ${r.meta.bmr} | TDEE ${r.meta.tdee} | 建议：${r.prescriptions[0]}`;
      if (navigator.clipboard) navigator.clipboard.writeText(txt).then(() => showToast('摘要已复制')).catch(() => showToast('已生成摘要'));
      else showToast('已生成摘要');
    },
    saveProfileForm() {
      state.profile.gender = document.getElementById('pf_gender').value;
      state.profile.age = parseInt(document.getElementById('pf_age').value) || state.profile.age;
      state.profile.height = parseFloat(document.getElementById('pf_height').value) || state.profile.height;
      state.profile.weight = parseFloat(document.getElementById('pf_weight').value) || state.profile.weight;
      state.profile.targetWeight = parseFloat(document.getElementById('pf_target').value) || state.profile.targetWeight;
      state.profile.bodyFat = parseFloat(document.getElementById('pf_bf').value) || state.profile.bodyFat;
      state.profile.waist = parseFloat(document.getElementById('pf_waist').value) || state.profile.waist;
      state.profile.activity = parseFloat(document.getElementById('pf_activity').value) || state.profile.activity;
      render();
      showToast('档案已保存，全站 7 日预算已重算');
    }
  };
})();

document.addEventListener('DOMContentLoaded', App.init);
