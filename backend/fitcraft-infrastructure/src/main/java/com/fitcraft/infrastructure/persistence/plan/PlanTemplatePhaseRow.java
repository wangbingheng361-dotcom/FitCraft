package com.fitcraft.infrastructure.persistence.plan;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * plan_template_phase 表映射.
 *
 * @author wbh.
 * @since 2026/12/16 22:58:20.
 */
@Getter
@Setter
@Table("plan_template_phase")
public class PlanTemplatePhaseRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 所属内置方案编码. */
  private String templateCode;

  /** 第几周. */
  private Integer weekNo;

  /** 阶段主题. */
  private String title;

  /** 本周重点说明. */
  private String description;
}
