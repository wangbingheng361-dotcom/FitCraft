package com.fitcraft.domain.shared;

/**
 * 错误码契约：每个限界上下文用一个实现本接口的枚举登记自己的错误码.
 *
 * <p>号段约定见 AGENTS.md：通用码 200–1000，identity 2xxx，body 3xxx，nutrition 4xxx，training 5xxx，plan
 * 6xxx。禁止在业务代码里出现裸数字错误码.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
public interface ErrorCode {

  /**
   * 返回对外暴露的数字错误码，前端据此分支处理.
   *
   * @return 错误码数值.
   */
  int getCode();

  /**
   * 返回默认提示语，抛异常时未给出带上下文的消息才使用它.
   *
   * @return 面向用户的提示语.
   */
  String getDefaultMessage();
}
