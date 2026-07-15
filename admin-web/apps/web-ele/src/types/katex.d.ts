declare module 'katex' {
  interface KatexRenderOptions {
    throwOnError?: boolean;
    output?: 'html' | 'mathml' | 'htmlAndMathml';
  }

  const katex: {
    renderToString: (expression: string, options?: KatexRenderOptions) => string;
  };

  export default katex;
}

