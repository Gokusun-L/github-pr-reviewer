package com.gokusun.prreviewer.cli;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RunModeTest {

  @Test
  void noArgumentsIsServerMode() {
    assertThat(RunMode.isCli(new String[0])).isFalse();
  }

  @Test
  void prWithValueIsCliMode() {
    assertThat(RunMode.isCli(new String[] {"--pr=1"})).isTrue();
  }

  @Test
  void barePrIsCliMode() {
    assertThat(RunMode.isCli(new String[] {"--pr"})).isTrue();
  }

  @Test
  void otherOptionsOnlyIsServerMode() {
    assertThat(RunMode.isCli(new String[] {"--owner=Gokusun-L", "--post"})).isFalse();
  }

  @Test
  void similarPrefixIsNotPrOption() {
    assertThat(RunMode.isCli(new String[] {"--prx=1", "--pr-foo"})).isFalse();
  }
}
