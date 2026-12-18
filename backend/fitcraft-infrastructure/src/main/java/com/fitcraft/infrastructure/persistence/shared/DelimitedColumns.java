package com.fitcraft.infrastructure.persistence.shared;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 逗号分隔列的编解码：小集合（伤病、标签）以 VARCHAR 存储，避免为少量取值建关联表.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
public final class DelimitedColumns {

  /** 列值分隔符. */
  private static final String DELIMITER = ",";

  /** 工具类不允许实例化. */
  private DelimitedColumns() {}

  /**
   * 把集合拼接为列值.
   *
   * @param values 待拼接的值；null 视为空集合.
   * @return 逗号分隔的列值，空集合返回空串.
   */
  public static String join(Collection<?> values) {
    if (values == null || values.isEmpty()) {
      return "";
    }
    return values.stream().map(String::valueOf).sorted().collect(Collectors.joining(DELIMITER));
  }

  /**
   * 把列值拆分为字符串列表，保留原顺序.
   *
   * @param column 逗号分隔的列值，可为 null 或空串.
   * @return 字符串列表.
   */
  public static List<String> splitToList(String column) {
    if (column == null || column.isBlank()) {
      return List.of();
    }
    return Arrays.stream(column.split(DELIMITER))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .toList();
  }

  /**
   * 把列值拆分为枚举集合.
   *
   * @param column 逗号分隔的枚举名，可为 null 或空串.
   * @param enumType 枚举类型.
   * @param <E> 枚举类型参数.
   * @return 枚举集合.
   */
  public static <E extends Enum<E>> Set<E> splitToEnumSet(String column, Class<E> enumType) {
    Set<E> result = EnumSet.noneOf(enumType);
    splitToList(column).forEach(name -> result.add(Enum.valueOf(enumType, name)));
    return result;
  }

  /**
   * 把有序列表拼接为列值，保留原顺序（如每周排期），与 {@link #join} 的排序拼接区分.
   *
   * @param values 待拼接的值.
   * @return 逗号分隔的列值，空列表返回空串.
   */
  public static String joinInOrder(List<?> values) {
    return values.stream().map(String::valueOf).collect(Collectors.joining(DELIMITER));
  }

  /**
   * 把列值拆分为有序的枚举列表，保留原顺序.
   *
   * @param column 逗号分隔的枚举名，可为 null 或空串.
   * @param enumType 枚举类型.
   * @param <E> 枚举类型参数.
   * @return 枚举列表.
   */
  public static <E extends Enum<E>> List<E> splitToEnumList(String column, Class<E> enumType) {
    return splitToList(column).stream().map(name -> Enum.valueOf(enumType, name)).toList();
  }
}
