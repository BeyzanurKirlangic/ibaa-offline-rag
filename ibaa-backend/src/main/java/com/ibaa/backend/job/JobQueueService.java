package com.ibaa.backend.job;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JobQueueService {

    private final Map<UUID, Job> jobs = new ConcurrentHashMap<>();

    public Job createDocumentProcessingJob(Long documentId) {
        Job job = Job.builder()
                .id(UUID.randomUUID())
                .type(JobType.DOCUMENT_PROCESSING)
                .status(JobStatus.QUEUED)
                .progress(0)
                .message("İşlem kuyruğa alındı.")
                .documentId(documentId)
                .createdAt(LocalDateTime.now())
                .build();

        jobs.put(job.getId(), job);

        return job;
    }

    public List<Job> getAllJobs() {
        return jobs.values()
                .stream()
                .sorted(Comparator.comparing(Job::getCreatedAt).reversed())
                .toList();
    }

    public Optional<Job> getJob(UUID jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public void markRunning(UUID jobId, String message) {
        Job job = getRequiredJob(jobId);
        job.setStatus(JobStatus.RUNNING);
        job.setProgress(0);
        job.setMessage(message);
        job.setStartedAt(LocalDateTime.now());
    }

    public void updateProgress(UUID jobId, int progress, String message) {
        Job job = getRequiredJob(jobId);
        job.setProgress(progress);
        job.setMessage(message);
    }

    public void markCompleted(UUID jobId, String message) {
        Job job = getRequiredJob(jobId);
        job.setStatus(JobStatus.COMPLETED);
        job.setProgress(100);
        job.setMessage(message);
        job.setFinishedAt(LocalDateTime.now());
    }

    public void markFailed(UUID jobId, String errorMessage) {
        Job job = getRequiredJob(jobId);
        job.setStatus(JobStatus.FAILED);
        job.setMessage("İşlem başarısız oldu.");
        job.setErrorMessage(errorMessage);
        job.setFinishedAt(LocalDateTime.now());
    }

    private Job getRequiredJob(UUID jobId) {
        return getJob(jobId)
                .orElseThrow(() -> new RuntimeException("Job bulunamadı: " + jobId));
    }
}