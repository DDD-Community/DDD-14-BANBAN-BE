package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface GetPushTargetsUseCase {

  List<UUID> getUserIds(LocalDate date, LocalTime notificationTime);
}
