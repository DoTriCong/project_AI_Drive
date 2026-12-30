// Đoán loại hoạt động từ chữ để chọn biểu tượng và ảnh minh hoạ. Chỉ ảnh hưởng phần hiển thị.
const word = (list) => new RegExp('(^|[^\\p{L}])(' + list + ')(?![\\p{L}])', 'iu');

// Thứ tự quan trọng: mục đứng trước được ưu tiên.
const RULES = [
  ['cafe', word('cà phê|cafe|coffee|trà sữa')],
  ['food', word('ăn|quán|nhà hàng|hải sản|lẩu|phở|bún|bánh|ẩm thực|cơm')],
  ['oldtown', word('phố cổ|hoa đăng|đèn lồng|chợ đêm')],
  ['beach', word('biển|bãi|tắm|đảo|lặn')],
  ['culture', word('chùa|bảo tàng|đền|lăng|tháp|di tích|văn miếu|hoàng thành|nhà thờ|làng|dinh|cố đô')],
  ['nature', word('núi|thác|hồ|rừng|đồi|vườn|suối|bà nà|mây|trekking|đèo|hang|động')],
  ['move', word('di chuyển|sân bay|chuyến bay|tàu|xe khách|thuê xe|đón xe')],
  ['stay', word('khách sạn|homestay|nhận phòng|trả phòng|nghỉ ngơi|resort')],
  ['shop', word('mua sắm|mua quà|chợ|siêu thị')],
];
const PHOTOS = ['food', 'oldtown', 'beach', 'culture', 'nature'];

export function categorize(item) {
  // Ưu tiên tên hoạt động, sau đó mới tới địa điểm
  for (const text of [item.activity, item.place]) {
    const hit = RULES.find(([, re]) => re.test(text || ''));
    if (hit) return { key: hit[0], photo: PHOTOS.includes(hit[0]) ? '/img/' + hit[0] + '-sm.webp' : null };
  }
  return { key: 'other', photo: null };
}

export function coverFor(destination) {
  const d = destination || '';
  if (word('hội an').test(d)) return '/img/oldtown.webp';
  if (word('đà nẵng|nha trang|phú quốc|quy nhơn|vũng tàu|mũi né|phan thiết|côn đảo|cát bà').test(d)) return '/img/beach.webp';
  if (word('đà lạt|sa pa|sapa|hà giang|ninh bình|mộc châu').test(d)) return '/img/nature.webp';
  return '/img/sunset.webp';
}
