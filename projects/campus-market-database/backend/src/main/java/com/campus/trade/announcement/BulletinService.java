package com.campus.trade.announcement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class BulletinService {

    private final List<Bulletin> store = Collections.synchronizedList(new ArrayList<>());
    private final AtomicLong seq = new AtomicLong(System.currentTimeMillis());

    public BulletinService() {
        store.add(new Bulletin(
                "seed-1",
                "平台公告",
                "欢迎光临校园二手平台。请诚信交易，当面验货；发布商品需遵守学校相关规定。",
                System.currentTimeMillis()));
    }

    public List<Bulletin> listPublic() {
        synchronized (store) {
            return List.copyOf(store);
        }
    }

    public Bulletin add(String title, String content) {
        synchronized (store) {
            Bulletin b = new Bulletin(UUID.randomUUID().toString(), title, content, System.currentTimeMillis());
            store.add(0, b);
            return b;
        }
    }

    public void remove(String id) {
        synchronized (store) {
            store.removeIf(x -> x.id().equals(id));
        }
    }
}
