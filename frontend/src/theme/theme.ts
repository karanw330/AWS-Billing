import { createTheme, type MantineColorsTuple } from '@mantine/core';

const harbor: MantineColorsTuple = [
  '#eef2fc', '#dfe6f9', '#c7d4f5', '#a8bbef', '#819CEB',
  '#6181D9', '#4467C4', '#3658AE', '#29468E', '#21376D',
];

export const theme = createTheme({
  colors: { harbor },
  primaryColor: 'harbor',
  primaryShade: { light: 6, dark: 4 },
  fontFamily: 'Inter Variable, Inter, system-ui, sans-serif',
  fontFamilyMonospace: '"SFMono-Regular", Consolas, "Liberation Mono", monospace',
  headings: { fontFamily: 'Inter Variable, Inter, system-ui, sans-serif', fontWeight: '650' },
  defaultRadius: '7px',
  focusRing: 'auto',
  white: '#fff',
});
