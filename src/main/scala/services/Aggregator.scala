package services

import domain.{CustomerId, DailyMetrics, Money, Transaction}
import java.time.{LocalDate, ZoneOffset}

object Aggregator:

  /** Compute daily totals and counts per customer. */
  def aggregate(xs: List[Transaction]): List[DailyMetrics] =
    xs
      .groupBy { tx =>
        val date = LocalDate.ofInstant(tx.occurredAt, ZoneOffset.UTC)
        (tx.customer, date)
      }
      .toList
      .map { case ((customer, date), ts) =>
        val total = ts.map(_.amount.value).sum
        DailyMetrics(customer, date, Money(total), ts.length.toLong)
      }
