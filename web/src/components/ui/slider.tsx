"use client";

import * as React from "react";
import * as SliderPrimitive from "@radix-ui/react-slider";
import { cn } from "@/lib/utils";

/** Machined dark slider: hairline track, knurled aluminium thumb. */
const Slider = React.forwardRef<
  React.ComponentRef<typeof SliderPrimitive.Root>,
  React.ComponentPropsWithoutRef<typeof SliderPrimitive.Root>
>(({ className, ...props }, ref) => (
  <SliderPrimitive.Root
    ref={ref}
    className={cn(
      "relative flex w-full touch-none select-none items-center py-2",
      className
    )}
    {...props}
  >
    <SliderPrimitive.Track className="relative h-[3px] w-full grow overflow-hidden rounded-full bg-[#171A20] shadow-[inset_0_1px_1px_rgba(0,0,0,0.6)]">
      <SliderPrimitive.Range className="absolute h-full bg-[#F8FAFC]/80" />
    </SliderPrimitive.Track>
    <SliderPrimitive.Thumb
      className="block h-5 w-3 rounded-[3px] border border-black/60 shadow-[0_2px_6px_rgba(0,0,0,0.6),inset_0_1px_0_rgba(255,255,255,0.7)] focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-white/70 disabled:opacity-50"
      style={{
        background:
          "repeating-linear-gradient(90deg, rgba(0,0,0,0.22) 0 1px, transparent 1px 3px), linear-gradient(180deg, #E5E7EB, #9CA3AF)",
      }}
    />
  </SliderPrimitive.Root>
));
Slider.displayName = SliderPrimitive.Root.displayName;

export { Slider };
