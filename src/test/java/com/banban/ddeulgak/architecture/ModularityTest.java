package com.banban.ddeulgak.architecture;

import com.banban.ddeulgak.DdeulgakApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

  @Test
  void verifiesModuleBoundaries() {
    ApplicationModules.of(DdeulgakApplication.class).verify();
  }
}
