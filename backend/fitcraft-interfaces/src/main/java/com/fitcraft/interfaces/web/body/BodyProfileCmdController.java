package com.fitcraft.interfaces.web.body;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.application.body.BodyProfileVo;
import com.fitcraft.application.body.SaveBodyProfileCmd;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 身体档案写接口.
 *
 * @author wbh.
 * @since 2026/12/15 06:41:50.
 */
@Tag(name = "身体档案")
@RestController
@RequestMapping("/api/v1/body")
@RequiredArgsConstructor
public class BodyProfileCmdController {

  /** 身体档案用例. */
  private final BodyProfileAppService bodyProfileAppService;

  /**
   * 保存当前用户的身体档案（不存在则新建）.
   *
   * @param userId 当前用户 id.
   * @param cmd 档案入参.
   * @return 保存后的档案.
   */
  @Operation(summary = "保存身体档案")
  @PutMapping("/profile")
  public Result<BodyProfileVo> saveProfile(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @Valid @RequestBody SaveBodyProfileCmd cmd) {
    return Result.success(bodyProfileAppService.saveProfile(userId, cmd));
  }
}
