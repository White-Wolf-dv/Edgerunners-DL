package com.edgerunners.dl.data

import com.edgerunners.dl.domain.DownloadJob
import com.edgerunners.dl.domain.DownloadRequestSpec
import com.edgerunners.dl.domain.JobStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory reactive queue shared cleanly between `DownloadService` and `MainViewModel`.
 */
class QueueRepository {

    private val _jobs = MutableStateFlow<List<DownloadJob>>(emptyList())
    val jobs: StateFlow<List<DownloadJob>> = _jobs.asStateFlow()

    fun enqueue(spec: DownloadRequestSpec): DownloadJob {
        val job = DownloadJob(
            id = UUID.randomUUID().toString(),
            spec = spec,
            status = JobStatus.QUEUED,
            statusLine = "در صف دانلود",
        )
        _jobs.update { listOf(job) + it }
        return job
    }

    fun requeue(jobId: String): DownloadJob? {
        var updated: DownloadJob? = null
        _jobs.update { list ->
            list.map { job ->
                if (job.id == jobId && (job.status == JobStatus.FAILED || job.status == JobStatus.CANCELLED)) {
                    val fresh = job.copy(
                        status = JobStatus.QUEUED,
                        progressPercent = 0f,
                        speedText = "",
                        etaText = "",
                        statusLine = "در صف دانلود",
                        errorMessage = null,
                    )
                    updated = fresh
                    fresh
                } else {
                    job
                }
            }
        }
        return updated
    }

    fun cancelIfActive(jobId: String): Boolean {
        var changed = false
        _jobs.update { list ->
            list.map { job ->
                val isActive = job.status == JobStatus.QUEUED ||
                    job.status == JobStatus.RUNNING ||
                    job.status == JobStatus.MERGING
                if (job.id == jobId && isActive) {
                    changed = true
                    job.copy(
                        status = JobStatus.CANCELLED,
                        statusLine = "توسط کاربر لغو شد",
                        speedText = "",
                        etaText = "",
                    )
                } else {
                    job
                }
            }
        }
        return changed
    }

    fun nextQueued(): DownloadJob? =
        _jobs.value.lastOrNull { it.status == JobStatus.QUEUED }

    fun getJob(jobId: String): DownloadJob? =
        _jobs.value.firstOrNull { it.id == jobId }

    fun updateJob(jobId: String, transform: (DownloadJob) -> DownloadJob) {
        _jobs.update { list ->
            list.map { if (it.id == jobId) transform(it) else it }
        }
    }

    fun removeJob(jobId: String) {
        _jobs.update { list -> list.filterNot { it.id == jobId } }
    }

    fun clearFinished() {
        _jobs.update { list ->
            list.filter { it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING || it.status == JobStatus.MERGING }
        }
    }
}
