package com.banban.ddeulgak.architecture;

import com.banban.ddeulgak.DdeulgakApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** 기능끼리는 서로의 port/in만 호출한다. */
class ModularityTest {

  @Test
  void verifiesModuleBoundaries() {
    ApplicationModules.of(DdeulgakApplication.class).verify();
  }
}
