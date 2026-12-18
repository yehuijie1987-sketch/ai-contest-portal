package com.ruoyi.contest.review;

import static org.junit.jupiter.api.Assertions.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.review.domain.ReviewScore;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewPlanTest {
    private ReviewScore score(int value,int weight) {
        ReviewScore s=new ReviewScore();
        s.total=BigDecimal.valueOf(value);
        s.expertWeight=weight;
        return s;
    }

    @Test void presetsAndInvalidTotals() {
        var presets=ReviewPlan.presets();
        assertEquals(5,presets.size());
        presets.forEach(ReviewPlan::validate);
        var plan=presets.get(2);
        plan.dimensions.get(0).max++;
        assertThrows(ServiceException.class,plan::validate);
    }

    @Test void minimumAndTrim() {
        var p=ReviewPlan.defaultPlan("A");
        p.method="trim";
        assertThrows(ServiceException.class,p::validate);
        p.reviewers=p.minimum=5;
        p.validate();
        assertNull(p.result(List.of(score(70,1)),0));
        assertEquals(new BigDecimal("80.00"),p.result(List.of(score(3,1),score(70,1),score(80,1),score(90,1),score(100,1)),0));
    }

    @Test void weightedAndCappedVotes() {
        var p=ReviewPlan.defaultPlan("B");
        p.method="weighted";
        p.votePercent=20;
        var scores=List.of(score(70,1),score(80,1),score(90,2));
        assertEquals(new BigDecimal("66.00"),p.result(scores,0));
        assertEquals(new BigDecimal("76.00"),p.result(scores,50));
        assertEquals(new BigDecimal("86.00"),p.result(scores,500));
    }
}
