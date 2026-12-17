package com.fitcraft.infrastructure.persistence.nutrition;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * eating_out_guide 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/17 03:20:00.
 */
@Getter
@Setter
@Table("eating_out_guide")
public class EatingOutGuideRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 外食场景. */
  private String scene;

  /** 优选（绿灯）. */
  private String recommended;

  /** 控量（黄灯）. */
  private String moderate;

  /** 避坑（红灯）. */
  private String avoid;

  /** 展示排序. */
  private Integer sortOrder;
}
