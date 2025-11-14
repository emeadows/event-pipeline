package infra

import cats.effect.{IO, Resource}
import fs2.io.file.Path
import java.nio.charset.StandardCharsets
import java.nio.file.{Files as JFiles}
import munit.CatsEffectSuite

class FileTransactionSourceSpec extends CatsEffectSuite:

  /** Create and clean up a temporary CSV file. */
  private def tempCsv(
      content: String
  ): Resource[IO, Path] =
    Resource.make {
      IO.blocking {
        val dir =
          JFiles.createTempDirectory("tx-source-test")
        val file = dir.resolve("input.csv")
        JFiles.write(
          file,
          content.getBytes(StandardCharsets.UTF_8)
        )
        Path.fromNioPath(file)
      }
    } { path =>
      IO.blocking {
        JFiles.deleteIfExists(path.toNioPath)
        JFiles.deleteIfExists(
          path.toNioPath.getParent
        )
      }.void
    }

  test("stream returns all lines from the file") {
    val csv =
      """id,customer_id,amount,timestamp
        |t1,c1,10.00,2024-10-10T10:00:00Z
        |t2,c2,20.50,2024-10-10T11:00:00Z
        |""".stripMargin

    tempCsv(csv).use { path =>
      val src = new FileTransactionSource[IO](path)

      src.stream.compile.toList.map { lines =>
        assertEquals(
          lines,
          List(
            "id,customer_id,amount,timestamp",
            "t1,c1,10.00,2024-10-10T10:00:00Z",
            "t2,c2,20.50,2024-10-10T11:00:00Z"
          )
        )
      }
    }
  }

  test("stream handles file without trailing newline") {
    val csv =
      """id,customer_id,amount,timestamp
        |t1,c1,10.00,2024-10-10T10:00:00Z""".stripMargin

    tempCsv(csv).use { path =>
      val src = new FileTransactionSource[IO](path)

      src.stream.compile.toList.map { lines =>
        assertEquals(lines.length, 2)
        assertEquals(
          lines.last,
          "t1,c1,10.00,2024-10-10T10:00:00Z"
        )
      }
    }
  }

  test("fromPath builds a source pointing to the file") {
    val csv =
      """id,customer_id,amount,timestamp
        |t1,c1,10.00,2024-10-10T10:00:00Z
        |""".stripMargin

    tempCsv(csv).use { path =>
      val src =
        FileTransactionSource.fromPath[IO](
          path.toString
        )

      src.stream.compile.toList.map { lines =>
        assertEquals(lines.head, "id,customer_id,amount,timestamp")
        assertEquals(lines.size, 2)
      }
    }
  }
