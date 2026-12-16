import { useId } from 'react';

const GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
const MAX_FLORETS = 240;
const SPACING = 10;

interface BloomProps {
  confirmed: number;
  pending: number;
  rejected?: number;
  className?: string;
}

/**
 * Uma hortênsia em que cada florzinha é um convidado: quem confirmou floresce, quem não respondeu
 * é botão, e quem não vem deixa só o contorno. Acima de 240 convidados a proporção é mantida.
 */
export function Bloom({ confirmed, pending, rejected = 0, className }: BloomProps) {
  const titleId = useId();
  const total = confirmed + pending + rejected;
  const scale = total > MAX_FLORETS ? MAX_FLORETS / total : 1;
  const open = Math.round(confirmed * scale);
  const buds = Math.round(pending * scale);
  const count = open + buds + Math.round(rejected * scale);
  const radius = SPACING * Math.sqrt(Math.max(count, 1)) + SPACING;

  return (
    <svg
      className={`bloom ${className ?? ''}`}
      viewBox={`${-radius} ${-radius} ${radius * 2} ${radius * 2}`}
      role="img"
      aria-labelledby={titleId}
    >
      <title id={titleId}>{`${confirmed} confirmados, ${pending} sem resposta, ${rejected} não vão`}</title>
      {Array.from({ length: count }, (_, index) => {
        const distance = SPACING * Math.sqrt(index + 0.5);
        const angle = index * GOLDEN_ANGLE;
        const position = `translate(${(distance * Math.cos(angle)).toFixed(2)} ${(distance * Math.sin(angle)).toFixed(2)})`;
        if (index < open) return <Floret key={index} transform={position} tone={index % 4} />;
        return (
          <circle key={index} transform={position} r={index < open + buds ? 3.4 : 2.6} className={index < open + buds ? 'bud' : 'absent'} />
        );
      })}
    </svg>
  );
}

function Floret({ transform, tone }: { transform: string; tone: number }) {
  return (
    <g transform={`${transform} rotate(${tone * 23})`} className={`floret tone-${tone}`}>
      <circle cx="0" cy="-3.6" r="3.9" />
      <circle cx="3.6" cy="0" r="3.9" />
      <circle cx="0" cy="3.6" r="3.9" />
      <circle cx="-3.6" cy="0" r="3.9" />
      <circle r="1.3" className="eye" />
    </g>
  );
}
