package com.graduation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.entity.Organization;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class OrganizationServiceImpl extends ServiceImpl<OrganizationMapper, Organization> implements OrganizationService {

    private static final int CODE_GENERATION_MAX_ATTEMPTS = 5;

    private final CacheHelper cacheHelper;

    @Override
    @Cacheable(value = "organizations", key = "'majors'")
    public List<Organization> getMajors() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "MAJOR");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder).orderByAsc(Organization::getId);

        // 同一院系下同名的多条记录代表不同年级/班级，而不是不同逻辑专业。
        // 面向资格申报、课题申报等“专业”选择场景时，仅返回一个代表记录。
        Map<String, Organization> logicalMajors = list(wrapper).stream()
                .collect(Collectors.toMap(this::logicalMajorKey, Function.identity(), (first, ignored) -> first, LinkedHashMap::new));
        return new ArrayList<>(logicalMajors.values());
    }

    @Override
    @Cacheable(value = "organizations", key = "'depts'")
    public List<Organization> getDepts() {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, "DEPT");
        wrapper.eq(Organization::getStatus, 1);
        wrapper.orderByAsc(Organization::getSortOrder);
        return list(wrapper);
    }

    @Override
    @Cacheable(value = "organizations", key = "'tree'")
    public List<Organization> getAllTree() {
        return list();
    }

    @Override
    public Organization getParent(Long orgId) {
        return getById(orgId);
    }

    @Override
    public boolean save(Organization entity) {
        validateOrganizationType(entity.getOrgType());
        normalizeFields(entity);
        validateDuplicate(entity, null);

        for (int attempt = 1; attempt <= CODE_GENERATION_MAX_ATTEMPTS; attempt++) {
            entity.setId(null);
            entity.setCode(generateOrganizationCode(entity.getOrgType()));
            try {
                boolean result = super.save(entity);
                if (result) {
                    cacheHelper.clearAfterCommit("organizations");
                }
                return result;
            } catch (DuplicateKeyException e) {
                if (attempt == CODE_GENERATION_MAX_ATTEMPTS) {
                    throw new IllegalStateException("机构编码生成失败，请稍后重试", e);
                }
            }
        }

        return false;
    }

    @Override
    public boolean updateById(Organization entity) {
        if (entity.getId() == null) {
            throw new IllegalArgumentException("机构ID不能为空");
        }
        Organization existing = super.getById(entity.getId());
        if (existing == null) {
            throw new IllegalArgumentException("机构不存在");
        }
        entity.setOrgType(existing.getOrgType());
        entity.setCode(existing.getCode());
        normalizeFields(entity);
        validateDuplicate(entity, entity.getId());

        boolean result = super.updateById(entity);
        if (result) {
            cacheHelper.clearAfterCommit("organizations");
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        boolean result = super.removeById(id);
        if (result) {
            cacheHelper.clearAfterCommit("organizations");
        }
        return result;
    }

    private String logicalMajorKey(Organization organization) {
        return String.valueOf(organization.getParentId()) + "|" + organization.getName().trim();
    }

    private String generateOrganizationCode(String orgType) {
        String prefix = switch (orgType) {
            case "COLLEGE" -> "COL";
            case "DEPT" -> "DEPT";
            case "MAJOR" -> "MAJ";
            default -> throw new IllegalArgumentException("不支持的机构类型: " + orgType);
        };

        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Organization::getCode).likeRight(Organization::getCode, prefix);
        int maxSequence = list(wrapper).stream()
                .map(Organization::getCode)
                .mapToInt(code -> parseSequence(code, prefix))
                .max()
                .orElse(0);
        return String.format(Locale.ROOT, "%s%03d", prefix, maxSequence + 1);
    }

    private int parseSequence(String code, String prefix) {
        if (code == null || !code.startsWith(prefix)) {
            return 0;
        }
        String sequence = code.substring(prefix.length());
        if (sequence.isEmpty() || !sequence.chars().allMatch(Character::isDigit)) {
            return 0;
        }
        try {
            return Integer.parseInt(sequence);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void validateOrganizationType(String orgType) {
        if (!"COLLEGE".equals(orgType) && !"DEPT".equals(orgType) && !"MAJOR".equals(orgType)) {
            throw new IllegalArgumentException("机构类型不合法");
        }
    }

    private void normalizeFields(Organization organization) {
        organization.setName(organization.getName() == null ? null : organization.getName().trim());
        if (organization.getParentId() != null && organization.getParentId() <= 0) organization.setParentId(null);
        if (!"MAJOR".equals(organization.getOrgType()) || organization.getClassName() == null) {
            organization.setClassName(null);
            return;
        }
        String className = organization.getClassName().trim();
        organization.setClassName(className.isEmpty() ? null : className);
    }

    private void validateDuplicate(Organization entity, Long excludeId) {
        if (entity.getName() == null || entity.getName().isBlank()) {
            throw new IllegalArgumentException("机构名称不能为空");
        }
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getOrgType, entity.getOrgType())
                .eq(Organization::getName, entity.getName())
                .ne(excludeId != null, Organization::getId, excludeId);
        if ("COLLEGE".equals(entity.getOrgType())) {
            // 学院名称在全局唯一，例如不能重复新增“计算机学院”。
        } else {
            wrapper.eq(Organization::getParentId, entity.getParentId());
            if ("MAJOR".equals(entity.getOrgType())) {
                if (entity.getClassName() == null) {
                    wrapper.isNull(Organization::getClassName);
                } else {
                    wrapper.eq(Organization::getClassName, entity.getClassName());
                }
            }
        }
        if (count(wrapper) > 0) {
            String label = "COLLEGE".equals(entity.getOrgType()) ? "学院" : "MAJOR".equals(entity.getOrgType()) ? "专业和班级" : "系";
            throw new IllegalArgumentException("已存在相同的" + label + "数据，不能重复新增");
        }
    }
}
