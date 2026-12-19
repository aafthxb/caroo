"use client";

import { useId } from "react";
import type { PaintFinish, VehicleType, ZonePaint } from "@/types/studio";

interface VehicleArtProps {
  vehicleType: VehicleType;
  bodyStyle: string;
  paints: Record<string, ZonePaint>;
  className?: string;
}

interface CarShape {
  body: string;
  glass: string[];
  roofY: number;
  hoodX: number;
}

const CAR_SHAPES: Record<string, CarShape> = {
  hatchback: {
    body: "M36 158 L38 122 Q40 112 54 109 L124 102 L156 68 Q164 60 180 60 L322 60 Q340 60 350 76 L384 106 L424 112 Q444 116 444 132 L444 158 Z",
    glass: [
      "M138 102 L162 72 Q167 67 178 67 L226 67 L226 102 Z",
      "M234 67 L322 67 Q334 67 340 78 L362 102 L234 102 Z",
    ],
    roofY: 67,
    hoodX: 384,
  },
  sedan: {
    body: "M30 158 L32 124 Q34 114 50 111 L130 104 L170 70 Q178 62 196 62 L306 62 Q324 62 336 76 L372 106 L430 112 Q452 116 452 132 L452 158 Z",
    glass: [
      "M150 104 L178 74 Q184 69 196 69 L236 69 L236 104 Z",
      "M244 69 L304 69 Q316 69 324 79 L352 104 L244 104 Z",
    ],
    roofY: 69,
    hoodX: 372,
  },
  suv: {
    body: "M34 158 L36 116 Q38 104 54 101 L120 96 L152 58 Q160 50 176 50 L352 50 Q370 50 378 64 L398 100 L430 106 Q448 110 448 128 L448 158 Z",
    glass: [
      "M136 96 L160 60 Q165 56 176 56 L236 56 L236 96 Z",
      "M244 56 L350 56 Q360 56 366 66 L384 96 L244 96 Z",
    ],
    roofY: 56,
    hoodX: 398,
  },
  coupe: {
    body: "M30 158 L32 126 Q36 116 52 113 L140 106 L190 76 Q200 68 220 68 L300 68 Q322 70 338 86 L368 108 L432 114 Q452 118 452 132 L452 158 Z",
    glass: [
      "M162 106 L196 80 Q202 75 218 75 L250 75 L250 106 Z",
      "M258 75 L298 75 Q312 76 322 86 L346 106 L258 106 Z",
    ],
    roofY: 75,
    hoodX: 368,
  },
};

function arc(cx: number, cy: number, r: number, a1: number, a2: number) {
  const p = (a: number) => [
    cx + Math.cos((a * Math.PI) / 180) * r,
    cy + Math.sin((a * Math.PI) / 180) * r,
  ];
  const [x1, y1] = p(a1);
  const [x2, y2] = p(a2);
  return `M${x1.toFixed(1)} ${y1.toFixed(1)} A${r} ${r} 0 0 1 ${x2.toFixed(1)} ${y2.toFixed(1)}`;
}

function finishOpacity(finish: PaintFinish) {
  return finish === "matte" ? 0.05 : finish === "metallic" ? 0.3 : 0.38;
}

function Wheel({
  cx,
  cy,
  r,
  rim,
  caliper,
  tire = "#0B0C0F",
}: {
  cx: number;
  cy: number;
  r: number;
  rim: string;
  caliper?: string;
  tire?: string;
}) {
  const rimR = r * 0.7;
  return (
    <g>
      <circle cx={cx} cy={cy} r={r} fill={tire} stroke="rgba(255,255,255,0.14)" strokeWidth="1" />
      <circle cx={cx} cy={cy} r={rimR} fill="#0A0B0E" stroke={rim} strokeWidth="3" />
      {caliper && (
        <path d={arc(cx, cy, rimR * 0.82, -70, -5)} stroke={caliper} strokeWidth="5" fill="none" strokeLinecap="round" />
      )}
      {Array.from({ length: 5 }).map((_, i) => {
        const a = (i * 72 - 90) * (Math.PI / 180);
        return (
          <line
            key={i}
            x1={cx}
            y1={cy}
            x2={cx + Math.cos(a) * rimR * 0.92}
            y2={cy + Math.sin(a) * rimR * 0.92}
            stroke={rim}
            strokeWidth="3.2"
            strokeLinecap="round"
          />
        );
      })}
      <circle cx={cx} cy={cy} r="4.5" fill={rim} />
    </g>
  );
}

export function VehicleArt({ vehicleType, bodyStyle, paints, className }: VehicleArtProps) {
  const uid = useId().replace(/:/g, "");
  const fallback: ZonePaint = { hex: "#64748B", finish: "gloss" };

  if (vehicleType === "car") {
    const shape = CAR_SHAPES[bodyStyle] ?? CAR_SHAPES.sedan;
    const body = paints.body_main ?? fallback;
    const roof = paints.roof ?? body;
    const hood = paints.hood ?? body;
    const rims = paints.rims ?? { hex: "#334155", finish: "metallic" };
    const caliper = paints.brake_calipers?.hex;
    const wheelXs = [124, 364];

    return (
      <svg viewBox="0 0 480 200" className={className} role="img" aria-label={`${bodyStyle} silhouette`}>
        <defs>
          <clipPath id={`${uid}-body`}>
            <path d={shape.body} />
          </clipPath>
          <linearGradient id={`${uid}-spec`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#fff" stopOpacity={finishOpacity(body.finish)} />
            <stop offset="0.38" stopColor="#fff" stopOpacity="0.04" />
            <stop offset="0.6" stopColor="#000" stopOpacity="0.08" />
            <stop offset="1" stopColor="#000" stopOpacity="0.5" />
          </linearGradient>
          <linearGradient id={`${uid}-glass`} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#1B212C" />
            <stop offset="1" stopColor="#07080A" />
          </linearGradient>
          <filter id={`${uid}-blur`} x="-20%" y="-200%" width="140%" height="500%">
            <feGaussianBlur stdDeviation="5" />
          </filter>
        </defs>

        <ellipse cx="244" cy="178" rx="196" ry="6" fill="#000" opacity="0.75" filter={`url(#${uid}-blur)`} />

        <path d={shape.body} fill={body.hex} />
        <g clipPath={`url(#${uid}-body)`}>
          <rect x="0" y="0" width="480" height={shape.roofY} fill={roof.hex} />
          <rect x={shape.hoodX} y="96" width="100" height="40" fill={hood.hex} />
          <rect x="0" y="0" width="480" height="200" fill={`url(#${uid}-spec)`} />
          <path d="M60 126 Q250 118 430 126" stroke="#fff" strokeOpacity="0.16" strokeWidth="1" fill="none" />
        </g>
        {shape.glass.map((d, i) => (
          <path key={i} d={d} fill={`url(#${uid}-glass)`} />
        ))}

        <rect x="426" y="118" width="14" height="5" rx="2" fill="#F1F5F9" opacity="0.92" />
        <rect x={bodyStyle === "suv" ? 36 : 32} y="124" width="8" height="4" rx="1.5" fill="#EF4444" opacity="0.9" />

        {wheelXs.map((cx) => (
          <circle key={`arch-${cx}`} cx={cx} cy="150" r="32" fill="#050607" />
        ))}
        {wheelXs.map((cx) => (
          <Wheel key={cx} cx={cx} cy={150} r={27} rim={rims.hex} caliper={caliper} />
        ))}
      </svg>
    );
  }

  // Bike
  const tank = paints.fuel_tank ?? fallback;
  const fairing = paints.front_fairing ?? tank;
  const fender = paints.fenders ?? tank;
  const frame = paints.frame_accents ?? { hex: "#8A909E", finish: "gloss" };
  const wheel = paints.wheels ?? frame;
  const sport = bodyStyle === "sport_bike";
  const cruiser = bodyStyle === "cruiser";

  return (
    <svg viewBox="0 0 480 200" className={className} role="img" aria-label={`${bodyStyle} silhouette`}>
      <defs>
        <linearGradient id={`${uid}-spec`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" stopOpacity={finishOpacity(tank.finish)} />
          <stop offset="0.5" stopColor="#fff" stopOpacity="0" />
          <stop offset="1" stopColor="#000" stopOpacity="0.45" />
        </linearGradient>
        <filter id={`${uid}-blur`} x="-20%" y="-200%" width="140%" height="500%">
          <feGaussianBlur stdDeviation="5" />
        </filter>
      </defs>

      <ellipse cx="240" cy="178" rx="170" ry="5" fill="#000" opacity="0.75" filter={`url(#${uid}-blur)`} />

      {/* Wheels */}
      {[120, 360].map((cx) => (
        <g key={cx}>
          <circle cx={cx} cy="140" r="36" fill="none" stroke="#0B0C0F" strokeWidth="9" />
          <circle cx={cx} cy="140" r="40.5" fill="none" stroke="rgba(255,255,255,0.12)" strokeWidth="1" />
          <circle cx={cx} cy="140" r="28" fill="none" stroke={wheel.hex} strokeWidth="3" />
          {Array.from({ length: 6 }).map((_, i) => {
            const a = (i * 60) * (Math.PI / 180);
            return (
              <line
                key={i}
                x1={cx}
                y1="140"
                x2={cx + Math.cos(a) * 27}
                y2={140 + Math.sin(a) * 27}
                stroke={wheel.hex}
                strokeWidth="2"
              />
            );
          })}
          <circle cx={cx} cy="140" r="4" fill={wheel.hex} />
        </g>
      ))}

      {/* Frame, swingarm, fork */}
      <path d="M232 100 L158 128 L120 140" stroke={frame.hex} strokeWidth="5" strokeLinecap="round" strokeLinejoin="round" fill="none" />
      <path d="M244 126 L128 142" stroke="#1D212A" strokeWidth="7" strokeLinecap="round" />
      <path d={cruiser ? "M360 140 L326 70" : "M360 140 L336 74"} stroke="#9CA3AF" strokeWidth="5" strokeLinecap="round" />
      <path d={cruiser ? "M326 70 L304 60" : "M336 74 L316 66"} stroke="#9CA3AF" strokeWidth="3" strokeLinecap="round" />

      {/* Engine + exhaust */}
      <path d="M214 102 L296 102 L290 142 L226 144 Z" fill="#14171D" stroke="rgba(255,255,255,0.1)" />
      <path d="M170 134 L262 152 L300 146" stroke="#2A2E38" strokeWidth="6" strokeLinecap="round" fill="none" />

      {/* Seat + tail */}
      <path
        d={cruiser ? "M96 92 L212 86 L228 100 L112 104 Z" : "M112 88 L214 82 L230 100 L126 102 Z"}
        fill="#0B0C0F"
        stroke="rgba(255,255,255,0.1)"
      />

      {/* Fenders */}
      <path d="M78 116 Q120 90 162 112 L154 118 Q120 102 88 122 Z" fill={fender.hex} />
      <path d="M330 110 Q360 94 392 112 L384 118 Q360 106 336 120 Z" fill={fender.hex} />

      {/* Tank */}
      <path
        d={cruiser ? "M204 84 Q246 58 296 72 Q312 80 312 94 L226 102 Z" : "M208 82 Q246 62 298 70 L318 94 L228 102 Z"}
        fill={tank.hex}
      />
      <path
        d={cruiser ? "M204 84 Q246 58 296 72 Q312 80 312 94 L226 102 Z" : "M208 82 Q246 62 298 70 L318 94 L228 102 Z"}
        fill={`url(#${uid}-spec)`}
      />

      {/* Fairing */}
      <path
        d={sport ? "M300 66 L350 80 L362 104 L326 118 L304 92 Z" : "M312 70 L346 78 L352 100 L326 112 L310 92 Z"}
        fill={fairing.hex}
      />
      <path
        d={sport ? "M300 66 L350 80 L362 104 L326 118 L304 92 Z" : "M312 70 L346 78 L352 100 L326 112 L310 92 Z"}
        fill={`url(#${uid}-spec)`}
      />
      <path d="M350 88 L360 90 L358 98 L348 96 Z" fill="#F1F5F9" opacity="0.92" />
    </svg>
  );
}
