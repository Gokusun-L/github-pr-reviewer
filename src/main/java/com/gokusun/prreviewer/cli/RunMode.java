package com.gokusun.prreviewer.cli;

/** 判定本次启动是命令行单次审查还是常驻服务。 */
public final class RunMode {

  private static final String PR_OPTION = "--pr";

  private RunMode() {}

  /**
   * 判断原始启动参数是否点名了 PR。
   *
   * @param rawArgs 进程原始参数，不能为 null；空数组表示没给任何参数
   * @return true 表示命令行单次审查；false 表示常驻服务
   */
  public static boolean isCli(String[] rawArgs) {
    for (String arg : rawArgs) {
      if (arg.equals(PR_OPTION) || arg.startsWith(PR_OPTION + "=")) {
        return true;
      }
    }
    return false;
  }
}
