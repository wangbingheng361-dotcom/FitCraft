import type { NutritionVo } from '@/api/types'

/** 一项营养素的展示文案. */
export interface MacroCell {
  label: string
  value: string
}

/**
 * 一份食材的蛋白、碳水、脂肪、纤维（克），热量单独展示。
 * 数值由后端领域层按克重算好下发，这里只拼接单位，不做计算。
 */
export function macroCells(nutrition: NutritionVo): MacroCell[] {
  return [
    { label: '蛋白', value: `${nutrition.proteinG}g` },
    { label: '碳水', value: `${nutrition.carbsG}g` },
    { label: '脂肪', value: `${nutrition.fatG}g` },
    { label: '纤维', value: `${nutrition.fiberG}g` },
  ]
}
