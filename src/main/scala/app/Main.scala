package app

import cats.effect.{ExitCode, IO, IOApp}
import config.AppConfig
import infra.{FileMetricsSink, FileTransactionSource}
import pipeline.Pipeline

object Main extends IOApp:

  def run(args: List[String]): IO[ExitCode] =
    AppConfig.load().flatMap(program).as(ExitCode.Success)

  /** Build and run the pipeline for a given configuration. Also makes tests easier. */
  def program(cfg: AppConfig): IO[Unit] =
    val src =
      FileTransactionSource.fromPath[IO](cfg.input.path)
    val sink =
      FileMetricsSink.toPath[IO](cfg.output.path)
    Pipeline.stream(src, sink).compile.drain
