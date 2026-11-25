package com.demo.usermanagebackend.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

/**
 * 分页返回体：{"records":[],"total":0,"pageNum":1,"pageSize":10}
 * 注意：MyBatis-Plus 的 Page 序列化出来是 size/current，字段名与前端约定不一致，
 * 所以统一转成这个对象再返回。
 */
@Data
public class PageResult<T> {

    private List<T> records;
    private long total;
    private long pageNum;
    private long pageSize;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> result = new PageResult<>();
        result.setRecords(page.getRecords());
        result.setTotal(page.getTotal());
        result.setPageNum(page.getCurrent());
        result.setPageSize(page.getSize());
        return result;
    }
}
