package com.fitcraft.infrastructure.persistence.nutrition;

import static com.fitcraft.infrastructure.persistence.nutrition.table.EatingOutGuideRowTableDef.EATING_OUT_GUIDE_ROW;

import com.fitcraft.domain.nutrition.EatingOutGuide;
import com.fitcraft.domain.nutrition.EatingOutGuideRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 外食指南仓储的 MyBatis-Flex 实现（只读参考数据）.
 *
 * @author wbh.
 * @since 2026/12/17 03:24:00.
 */
@Repository
@RequiredArgsConstructor
public class EatingOutGuideRepositoryImpl implements EatingOutGuideRepository {

  /** eating_out_guide Mapper. */
  private final EatingOutGuideMapper guideMapper;

  /** Row 与领域模型的转换. */
  private final DietRowConverter converter;

  /**
   * 查询全部外食指南.
   *
   * @return 指南，按运营排序.
   */
  @Override
  public List<EatingOutGuide> findAll() {
    return converter.toGuides(
        guideMapper.selectListByQuery(
            QueryWrapper.create()
                .orderBy(EATING_OUT_GUIDE_ROW.SORT_ORDER.asc(), EATING_OUT_GUIDE_ROW.ID.asc())));
  }
}
