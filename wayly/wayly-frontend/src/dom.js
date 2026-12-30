// Tiện ích DOM dùng chung. Chỉ dùng textContent: nội dung người dùng và AI không bao giờ chạy như HTML.
const SVG_NS = 'http://www.w3.org/2000/svg';

export function el(tag, opts, children) {
  const node = document.createElement(tag);
  if (opts) {
    if (opts.className) node.className = opts.className;
    if (opts.text != null) node.textContent = opts.text;
    if (opts.attrs) Object.keys(opts.attrs).forEach((k) => node.setAttribute(k, opts.attrs[k]));
  }
  (children || []).forEach((c) => c && node.append(c));
  return node;
}

export function icon(name, cls = 'ic') {
  const svg = document.createElementNS(SVG_NS, 'svg');
  svg.setAttribute('class', cls);
  svg.setAttribute('aria-hidden', 'true');
  const use = document.createElementNS(SVG_NS, 'use');
  use.setAttribute('href', '/icons.svg#i-' + name);
  svg.append(use);
  return svg;
}

const nf = new Intl.NumberFormat('vi-VN');
export const num = (n) => nf.format(Math.round(n || 0));
export const money = (n) => num(n) + ' ₫';
