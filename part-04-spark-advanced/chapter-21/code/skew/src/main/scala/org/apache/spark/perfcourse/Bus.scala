package org.apache.spark.perfcourse

import org.apache.spark.SparkContext

/** Spark delivers listener events on a background thread. Before we read our metrics, we wait until every event
  * of the action we measured has been delivered. `listenerBus` is internal to Spark (private[spark]), which is
  * why this one helper lives in an org.apache.spark package. Fine for a course tool; not an API to build products on. */
object Bus {
  def drain(sc: SparkContext): Unit = sc.listenerBus.waitUntilEmpty()
}
