package com.ibaa.backend.controller;

import com.ibaa.backend.job.Job;
import com.ibaa.backend.job.JobQueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class JobController {

    private final JobQueueService jobQueueService;

    @GetMapping
    public List<Job> getAllJobs() {
        return jobQueueService.getAllJobs();
    }

    @GetMapping("/{jobId}")
    public Job getJobById(@PathVariable UUID jobId) {
        return jobQueueService.getJob(jobId)
                .orElseThrow(() -> new RuntimeException("Job bulunamadı: " + jobId));
    }
}