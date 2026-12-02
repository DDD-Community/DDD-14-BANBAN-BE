package com.banban.ddeulgak.architecture;

import java.util.stream.Stream;
import org.springframework.modulith.core.ApplicationModuleDetectionStrategy;
import org.springframework.modulith.core.ApplicationModuleInformation;
import org.springframework.modulith.core.JavaPackage;
import org.springframework.modulith.core.NamedInterfaces;

/**
 * 다른 기능에서 port/in을 참조할 수 있게 한다.
 *
 * <p>Spring Modulith 기본 설정은 기능 패키지 바로 아래 클래스만 참조를 허용한다.
 */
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
