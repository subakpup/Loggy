export const AVATAR_COLOR_PALETTE = [
  'bg-gradient-to-br from-[#22d3ee] to-[#3b82f6]', // cyan -> blue
  'bg-gradient-to-br from-[#34d399] to-[#10b981]', // emerald
  'bg-gradient-to-br from-[#a3e635] to-[#65a30d]', // lime -> green
  'bg-gradient-to-br from-[#facc15] to-[#f59e0b]', // amber
  'bg-gradient-to-br from-[#fb923c] to-[#f97316]', // orange
  'bg-gradient-to-br from-[#f472b6] to-[#ec4899]', // pink
  'bg-gradient-to-br from-[#f87171] to-[#ef4444]', // red
  'bg-gradient-to-br from-[#c084fc] to-[#8b5cf6]', // purple
  'bg-gradient-to-br from-[#818cf8] to-[#6366f1]', // indigo
  'bg-gradient-to-br from-[#2dd4bf] to-[#14b8a6]', // teal
  'bg-gradient-to-br from-[#fda4af] to-[#fb7185]', // rose
  'bg-gradient-to-br from-[#38bdf8] to-[#0ea5e9]', // sky
];

const hashString = (seed: string) => {
  let hash = 0;
  for (let i = 0; i < seed.length; i += 1) {
    hash = ((hash << 5) - hash + seed.charCodeAt(i)) | 0;
  }
  return hash;
};

const shufflePalette = (seed: string) => {
  const palette = [...AVATAR_COLOR_PALETTE];
  let hash = hashString(seed);
  for (let i = palette.length - 1; i > 0; i -= 1) {
    hash = ((hash << 5) - hash + i) | 0;
    const j = Math.abs(hash) % (i + 1);
    [palette[i], palette[j]] = [palette[j], palette[i]];
  }
  return palette;
};

type MemberLike = {
  userId: number | string;
};

export const buildAvatarColorMap = (
  members: MemberLike[] | null | undefined,
  meetingId: number | string
) => {
  const map = new Map<number, string>();
  if (!members || members.length === 0) return map;

  const numericSeed = typeof meetingId === 'number' ? meetingId : Number(meetingId);
  const seedBase = Number.isNaN(numericSeed) ? 'default' : String(meetingId ?? 'default');
  const palette = shufflePalette(seedBase);
  const allowDuplicates = members.length > palette.length;
  const used = new Set<string>();
  const fallbackMembers: MemberLike[] = [];

  const groupedByPreferred = new Map<number, MemberLike[]>();
  members.forEach((member) => {
    const preferredIndex = Math.abs(hashString(`${seedBase}-${member.userId}`)) % palette.length;
    const group = groupedByPreferred.get(preferredIndex) || [];
    group.push(member);
    groupedByPreferred.set(preferredIndex, group);
  });

  for (let i = 0; i < palette.length; i += 1) {
    const group = groupedByPreferred.get(i);
    if (!group || group.length === 0) continue;

    group.sort((a, b) => Number(a.userId) - Number(b.userId));
    const preferredColor = palette[i];

    map.set(Number(group[0].userId), preferredColor);
    used.add(preferredColor);

    if (group.length > 1) {
      fallbackMembers.push(...group.slice(1));
    }
  }

  if (fallbackMembers.length > 0) {
    fallbackMembers.sort((a, b) => {
      const pa = Math.abs(hashString(`${seedBase}-${a.userId}`)) % palette.length;
      const pb = Math.abs(hashString(`${seedBase}-${b.userId}`)) % palette.length;
      if (pa !== pb) return pa - pb;
      return Number(a.userId) - Number(b.userId);
    });

    if (allowDuplicates) {
      fallbackMembers.forEach((member) => {
        const preferredIndex = Math.abs(hashString(`${seedBase}-${member.userId}`)) % palette.length;
        map.set(Number(member.userId), palette[preferredIndex]);
      });
    } else {
      let paletteIndex = 0;
      fallbackMembers.forEach((member) => {
        while (used.has(palette[paletteIndex])) {
          paletteIndex = (paletteIndex + 1) % palette.length;
        }
        map.set(Number(member.userId), palette[paletteIndex]);
        used.add(palette[paletteIndex]);
        paletteIndex = (paletteIndex + 1) % palette.length;
      });
    }
  }

  return map;
};

export const getAvatarColor = (map: Map<number, string>, userId?: number | string) => {
  if (userId === undefined || userId === null) return AVATAR_COLOR_PALETTE[0];
  const key = typeof userId === 'string' ? Number(userId) : userId;
  return map.get(key) || AVATAR_COLOR_PALETTE[0];
};
