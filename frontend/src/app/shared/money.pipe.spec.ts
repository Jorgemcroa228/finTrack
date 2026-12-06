import { MoneyPipe } from './money.pipe';

describe('MoneyPipe', () => {
  const pipe = new MoneyPipe();
  const plain = (value: string) => value.replace(/\s/g, ' ');

  it('formats with thousands separator and two decimals', () => {
    expect(plain(pipe.transform(1234.5))).toBe('$ 1.234,50');
  });

  it('formats zero, null and negatives', () => {
    expect(plain(pipe.transform(0))).toBe('$ 0,00');
    expect(plain(pipe.transform(null))).toBe('$ 0,00');
    expect(plain(pipe.transform(-150.25))).toContain('150,25');
    expect(pipe.transform(-150.25)).toContain('-');
  });
});
