package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.DietAlertCode;
import com.fitcraft.domain.nutrition.DietAlertLevel;
import com.fitcraft.domain.nutrition.DietFixAction;

/**
 * 一条饮食把关提醒.
 *
 * @param code 提醒种类；一键补充时作为接口路径参数.
 * @param level 级别.
 * @param title 标题.
 * @param detail 说明.
 * @param fixLabel 一键修正按钮文案；没有一键修正时为 null.
 * @param fixAction 一键修正方式；没有一键修正时为 null.
 * @param excessKcal 超出预算的热量，单位 kcal；只有超预算提醒有值，用于打开大餐对冲.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietAlertVo(
    DietAlertCode code,
    DietAlertLevel level,
    String title,
    String detail,
    String fixLabel,
    DietFixAction fixAction,
    Integer excessKcal) {}
