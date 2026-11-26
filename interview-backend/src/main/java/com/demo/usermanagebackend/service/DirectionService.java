package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.dto.DirectionVO;
import com.demo.usermanagebackend.mapper.DirectionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.model.JobDirection;

import java.util.List;

@Service
public class DirectionService {

    @Autowired
    private DirectionMapper directionMapper;

    public List<DirectionVO> listAll() {
        return directionMapper.selectDirectionList();
    }

    public DirectionVO create(JobDirection direction) {
        //1.校验名称
        if (direction.getName() == null || direction.getName().isBlank()) {
            throw BusinessException.badRequest("方向名称不能为空");
        }
        String name = direction.getName().trim();
        if (name.length() > 50) {
            throw BusinessException.badRequest("方向名称最多为50个字");
        }
        direction.setName(name);

        //2.查重名
        Long count = directionMapper.selectCount(
                new LambdaQueryWrapper<JobDirection>().eq(JobDirection::getName, name));
        if (count != null && count > 0) {
            throw new BusinessException(409, "该方向已存在");
        }

        //3.补默认值
        if (direction.getRoundCount() == null || direction.getRoundCount() < 1) {
            direction.setRoundCount(2);
        }
        if (direction.getDescription() != null && direction.getDescription().isBlank()) {
            direction.setDescription(null);
        }

       //4.插入数据库
        directionMapper.insert(direction);

        //5.组装返回对象
        DirectionVO vo = new DirectionVO();
        vo.setId(direction.getId());
        vo.setName(direction.getName());
        vo.setDescription(direction.getDescription());
        vo.setRoundCount(direction.getRoundCount());
        vo.setQuestionCount(0L);
        return vo;
    }
}
