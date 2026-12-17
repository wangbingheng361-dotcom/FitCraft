package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.PlanTemplateRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 方案库查询用例；内置方案只有个位数，列表直接附带详情与分周阶段.
 *
 * @author wbh.
 * @since 2026/12/16 23:18:10.
 */
@Service
@RequiredArgsConstructor
public class PlanTemplateQueryService {

  /** 内置方案仓储. */
  private final PlanTemplateRepository planTemplateRepository;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /**
   * 查询上架中的内置方案.
   *
   * @return 方案视图列表.
   */
  public List<PlanTemplateVo> listTemplates() {
    return planAssembler.toTemplateVos(planTemplateRepository.findEnabled());
  }
}
