package com.example.Bajaj.demo.repository;
import com.example.Bajaj.demo.entity.SolutionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolutionRepository extends JpaRepository<SolutionRecord, Long> {}

