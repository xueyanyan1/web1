package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.entity.Requirement;
import com.jscm.yxtyg.mapper.RequirementMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 需求导入单行保存服务（独立 Spring Bean，避免接口代理问题）
 */
@Service
public class RequirementImportRowService {

    @Autowired
    private RequirementMapper requirementMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void save(Requirement requirement) {
        requirementMapper.insert(requirement);
    }
}
