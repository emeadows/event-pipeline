package app

import cats.effect.IO
import config.{AppConfig, InputConfig, OutputConfig}
import fs2.io.file.Path
import java.nio.charset.StandardCharsets
import java.nio.file.{Files as JFiles}
import munit.CatsEffectSuite

class MainSpec extends CatsEffectSuite:

  /** Create a temporary config, input CSV and output path. */
  private def withTempConfig[A](
      f: (AppConfig, Path) => IO[A]
  ): IO[A] =
    IO.blocking {
      val dir =
        JFiles.createTempDirectory("main-spec")
      val inputPath =
        dir.resolve("input.csv")
      val outputPath =
        dir.resolve("output.jsonl")

      val csv =
        """id,customer_id,amount,timestamp
          |t1,c1,10.00,2024-10-10T10:00:00Z
          |""".stripMargin

      JFiles.write(
        inputPath,
        csv.getBytes(StandardCharsets.UTF_8)
      )

      val cfg = AppConfig(
        input = InputConfig(inputPath.toString),
        output = OutputConfig(outputPath.toString)
      )

      (cfg, Path.fromNioPath(outputPath), dir)
    }.bracket { case (cfg, outPath, _) =>
      f(cfg, outPath)
    } { case (_, _, dir) =>
      IO.blocking {
        JFiles
          .walk(dir)
          .sorted(java.util.Comparator.reverseOrder())
          .forEach(p => JFiles.deleteIfExists(p))
      }.void
    }

  test("program completes and writes an output file.") {
    withTempConfig { (cfg, outPath) =>
      for {
        _ <- Main.program(cfg)
        exists <- IO.blocking(
          JFiles.exists(outPath.toNioPath)
        )
        size <- IO.blocking(
          if exists then JFiles.size(outPath.toNioPath)
          else 0L
        )
      } yield {
        assert(exists, "expected output file to exist")
        assert(
          size > 0L,
          s"expected non-empty output file, got $size"
        )
      }
    }
  }
