package com.ruoyi.contest.service;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.service.RosterService.*;

class RosterTest {
    private final Policy policy=new Policy();
    private final Form form=new Form();
    private final TeamService.Rules rules=new TeamService.Rules(2,3,1,1);
    private Person add(String number) {
        Person p=new Person();
        p.realName="张同学";
        p.studentNo=number;
        form.members.add(p);
        return p;
    }
    @Test void enforceRosterAndIdentity() {
        form.teamName=" 体验队 ";
        add("001");
        assertThrows(ServiceException.class,()->RosterService.validate(form,policy,rules));
        Person second=add(" 001 ");
        assertThrows(ServiceException.class,()->RosterService.validate(form,policy,rules));
        second.studentNo="002";
        RosterService.validate(form,policy,rules);
        assertEquals("体验队",form.teamName);
        second.userName="Student";
        form.members.get(0).userName="student";
        assertThrows(ServiceException.class,()->RosterService.validate(form,policy,rules));
    }
    @Test void enforceSchoolRules() {
        form.teamName="测试";
        form.college="艺术";
        add("01").college="艺术";
        Person second=add("02");
        second.college="其他";
        policy.sameCollege=true;
        assertThrows(ServiceException.class,()->RosterService.validate(form,policy,rules));
        second.college="艺术";
        policy.advisorRequired=true;
        assertThrows(ServiceException.class,()->RosterService.validate(form,policy,rules));
        Advisor advisor=new Advisor();
        advisor.name="指导教师";
        form.advisors.add(advisor);
        RosterService.validate(form,policy,rules);
    }
}
