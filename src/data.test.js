import { describe, expect, it } from 'vitest';
import { canMakePublic, initialGalleries, PUBLIC_LIMIT } from './data.js';

describe('gallery data', () => {
  it('includes every required gallery', () => {
    expect(initialGalleries.map(({ name }) => name)).toEqual(expect.arrayContaining(['Casamentos', 'Ensaios', 'Eventos', 'Astrofotografia', 'Portfólio', 'Página inicial']));
  });
  it('limits the public selection to five images', () => {
    const images = Array.from({ length: PUBLIC_LIMIT }, (_, index) => ({ id: String(index), isPublic: true }));
    images.push({ id: 'private', isPublic: false });
    expect(canMakePublic(images, 'private')).toBe(false);
    expect(canMakePublic(images, '0')).toBe(true);
  });
});
