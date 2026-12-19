import React from "react";

const common = {
  width: 28,
  height: 28,
  viewBox: "0 0 28 28",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 1.5,
  strokeLinecap: "round" as const,
  strokeLinejoin: "round" as const,
};

/** Clean line-art icons per part slot. */
export function SlotIcon({ slot, className }: { slot: string; className?: string }) {
  switch (slot) {
    case "wheels":
      return (
        <svg {...common} className={className} aria-hidden>
          <circle cx="14" cy="14" r="10" />
          <circle cx="14" cy="14" r="2.5" />
          {[0, 72, 144, 216, 288].map((a) => (
            <line
              key={a}
              x1={14 + Math.cos(((a - 90) * Math.PI) / 180) * 3}
              y1={14 + Math.sin(((a - 90) * Math.PI) / 180) * 3}
              x2={14 + Math.cos(((a - 90) * Math.PI) / 180) * 9}
              y2={14 + Math.sin(((a - 90) * Math.PI) / 180) * 9}
            />
          ))}
        </svg>
      );
    case "spoiler":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M3 10 L25 7 L24 12 L4 14 Z" />
          <path d="M9 14 L8 21 M19 12 L20 19" />
        </svg>
      );
    case "front_lip":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M3 16 L25 16" />
          <path d="M5 16 L8 21 L20 21 L23 16" />
          <path d="M6 11 L22 11" strokeOpacity="0.5" />
        </svg>
      );
    case "roof_rails":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M3 18 Q14 12 25 18" />
          <path d="M6 16 L6 12 L22 12 L22 16" />
          <path d="M3 22 L25 22" strokeOpacity="0.5" />
        </svg>
      );
    case "side_skirts":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M3 17 L25 17 L22 21 L6 21 Z" />
          <path d="M3 12 L25 12" strokeOpacity="0.5" />
        </svg>
      );
    case "exhaust":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M3 17 L14 17 Q18 17 20 14 L22 11" />
          <path d="M20 9 L25 13 L22 16 L18 12 Z" />
        </svg>
      );
    case "mirrors":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M4 22 L13 13" />
          <rect x="13" y="6" width="11" height="9" rx="3" />
        </svg>
      );
    case "visor":
      return (
        <svg {...common} className={className} aria-hidden>
          <path d="M5 22 Q6 8 20 7 L24 8 Q18 12 17 22" />
          <path d="M5 22 L17 22" />
        </svg>
      );
    default:
      return (
        <svg {...common} className={className} aria-hidden>
          <rect x="5" y="5" width="18" height="18" rx="3" />
        </svg>
      );
  }
}
