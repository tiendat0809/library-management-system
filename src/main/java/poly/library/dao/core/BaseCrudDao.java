package poly.library.dao.core;

import java.util.List;
import java.util.Optional;

public abstract class BaseCrudDao<T, K> {

    public abstract K insert(T t);

    public abstract boolean update(T t);

    public abstract boolean delete(K id);

    public abstract Optional<T> findById(K id);

    public abstract List<T> findAll();
}
