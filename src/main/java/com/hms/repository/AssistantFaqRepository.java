package com.hms.repository;

import com.hms.model.AssistantFaq;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssistantFaqRepository extends JpaRepository<AssistantFaq, String> {
    List<AssistantFaq> findByApprovedTrue();
    List<AssistantFaq> findByApprovedFalseOrderByCategoryAscTitleAsc();
    List<AssistantFaq> findByApprovedFalseAndDemoContentTrueOrderByCategoryAscTitleAsc();
    List<AssistantFaq> findAllByOrderByCategoryAscTitleAsc();
}