package com.campus.lostfound.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.service.LostItemService;
import org.springframework.stereotype.Service;

@Service
public class LostItemServiceImpl extends ServiceImpl<LostItemMapper, LostItem> implements LostItemService {
}
