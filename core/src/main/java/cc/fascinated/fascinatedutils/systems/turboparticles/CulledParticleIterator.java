package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import lombok.RequiredArgsConstructor;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Skips elements the cull worker has hidden, so the render loop never frustum-tests or extracts them. Elements that are
 * not {@link Cullable} are never skipped.
 *
 * @param <T> the element type of the wrapped iterator
 */
@RequiredArgsConstructor
public class CulledParticleIterator<T> implements Iterator<T> {
    private final Iterator<T> delegate;
    private T nextElement;
    private boolean nextReady;
    private boolean canRemove;

    @Override
    public boolean hasNext() {
        while (!nextReady && delegate.hasNext()) {
            canRemove = false;
            T element = delegate.next();
            if (!(element instanceof Cullable cullable) || !cullable.alumite$isCulled()) {
                nextElement = element;
                nextReady = true;
            }
        }
        return nextReady;
    }

    @Override
    public T next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        T element = nextElement;
        nextElement = null;
        nextReady = false;
        canRemove = true;
        return element;
    }

    @Override
    public void remove() {
        if (!canRemove) {
            throw new IllegalStateException();
        }
        canRemove = false;
        delegate.remove();
    }
}
