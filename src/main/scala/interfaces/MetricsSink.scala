package algebra

import domain.DailyMetrics

/** Sink that persists aggregated metrics. */
trait MetricsSink[F[_]]:

  /** Write a batch of aggregated daily metrics. */
  def write(metrics: List[DailyMetrics]): F[Unit]
