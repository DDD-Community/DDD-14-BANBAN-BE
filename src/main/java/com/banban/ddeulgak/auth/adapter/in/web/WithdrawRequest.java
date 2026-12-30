package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.WithdrawCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

record WithdrawRequest(
    @Schema(description = "Apple 계정이면 필수. 탈퇴 직전 Apple 재인증으로 받은 authorizationCode")
        String authorizationCode,
    @Schema(
            description = "탈퇴 사유. 생략 가능",
            allowableValues = {
              "RARELY_USED",
              "IDEAS_UNMET",
              "TOO_MANY_NOTIFICATIONS",
              "USING_OTHER_SERVICE",
              "OTHER"
            },
            example = "[\"RARELY_USED\", \"OTHER\"]")
        @Size(max = 5)
        List<
                @Pattern(
                    regexp =
                        "RARELY_USED|IDEAS_UNMET|TOO_MANY_NOTIFICATIONS|USING_OTHER_SERVICE|OTHER")
                String>
            reasons,
    @Schema(description = "기타 사유 직접 입력. 100자 이내", example = "원하는 분야가 없어요") @Size(max = 100)
        String detail) {

  WithdrawCommand toCommand(UUID userId) {
    return new WithdrawCommand(
        userId, authorizationCode, reasons == null ? List.of() : reasons, detail);
  }
}
