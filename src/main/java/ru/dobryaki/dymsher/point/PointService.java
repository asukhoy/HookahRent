package ru.dobryaki.dymsher.point;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PointService {

    private final PointProvider provider;

    public PointService(PointProvider provider) {
        this.provider = provider;
    }

    public List<PointView> list() {
        return provider.list();
    }
}
