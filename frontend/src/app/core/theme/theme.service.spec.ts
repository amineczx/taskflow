import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  beforeEach(() => localStorage.clear());

  it('applies the theme to the document and remembers it', () => {
    localStorage.setItem('taskflow.theme', 'light');
    const themes = TestBed.inject(ThemeService);

    themes.toggle();
    TestBed.tick();

    expect(document.documentElement.dataset['theme']).toBe('dark');
    expect(localStorage.getItem('taskflow.theme')).toBe('dark');
  });
});
