package com.ghq.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ghq.backend.entity.RemoteCommandRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 远程命令记录 Mapper。
 */
@Mapper
public interface RemoteCommandRecordMapper extends BaseMapper<RemoteCommandRecord> {
}

