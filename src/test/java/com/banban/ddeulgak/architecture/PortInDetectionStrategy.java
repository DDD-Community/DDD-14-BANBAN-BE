package com.banban.ddeulgak.architecture;

import java.util.stream.Stream;
import org.springframework.modulith.core.ApplicationModuleDetectionStrategy;
import org.springframework.modulith.core.ApplicationModuleInformation;
import org.springframework.modulith.core.JavaPackage;
import org.springframework.modulith.core.NamedInterfaces;

public class PortInDetectionStrategy implements ApplicationModuleDetectionStrategy {

  private static final ApplicationModuleDetectionStrategy DEFAULT =
      ApplicationModuleDetectionStrategy.directSubPackage();

  @Override
  public Stream<JavaPackage> getModuleBasePackages(JavaPackage basePackage) {
    return DEFAULT.getModuleBasePackages(basePackage);
  }

  @Override
  public NamedInterfaces detectNamedInterfaces(
      JavaPackage basePackage, ApplicationModuleInformation information) {
    return DEFAULT
        .detectNamedInterfaces(basePackage, information)
        .and(
            NamedInterfaces.builder(basePackage)
                .matching("application.port.in")
                .recursive()
                .build());
  }
}
