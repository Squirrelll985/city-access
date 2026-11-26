package com.campus.lostfound.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.service.FoundItemService;
import org.springframework.stereotype.Service;

@Service
public class FoundItemServiceImpl extends ServiceImpl<FoundItemMapper, FoundItem> implements FoundItemService {
}
