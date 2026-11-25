package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.dto.DirectionVO;
import com.demo.usermanagebackend.mapper.DirectionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DirectionService {

    @Autowired
    private DirectionMapper directionMapper;

    public List<DirectionVO> listAll() {
        return directionMapper.selectDirectionList();
    }
}
