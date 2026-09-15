const art = (name, color1, color2, accent) => {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 800"><defs><linearGradient id="g" x2="1" y2="1"><stop stop-color="${color1}"/><stop offset="1" stop-color="${color2}"/></linearGradient><filter id="n"><feTurbulence baseFrequency=".7" numOctaves="3" stitchTiles="stitch"/><feBlend in="SourceGraphic" mode="soft-light"/></filter></defs><rect width="1200" height="800" fill="url(#g)"/><circle cx="900" cy="180" r="110" fill="${accent}" opacity=".72"/><path d="M0 670 Q240 460 470 640 T930 540 T1200 610 V800 H0Z" fill="#080807" opacity=".68"/><rect width="1200" height="800" filter="url(#n)" opacity=".18"/><text x="60" y="735" fill="white" font-family="serif" font-size="28" letter-spacing="8" opacity=".85">${name.toUpperCase()}</text></svg>`;
  return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`;
};

export const initialGalleries = [
  { id: 'casamentos', name: 'Casamentos', description: 'Histórias de amor contadas em cada detalhe.', cover: true, images: [
    { id: 'c1', name: 'Votos ao pôr do sol', src: art('Votos ao pôr do sol', '#35261e', '#a66242', '#f8ca89'), isPublic: true },
    { id: 'c2', name: 'Celebração', src: art('Celebração', '#171311', '#65513f', '#e7d3b5'), isPublic: true },
    { id: 'c3', name: 'Primeira dança', src: art('Primeira dança', '#1e1722', '#68465f', '#ffd6ad'), isPublic: true }
  ]},
  { id: 'ensaios', name: 'Ensaios', description: 'Retratos autênticos, luz e personalidade.', cover: true, images: [
    { id: 'e1', name: 'Luz dourada', src: art('Luz dourada', '#786048', '#c79d69', '#fff2cb'), isPublic: true },
    { id: 'e2', name: 'Horizonte', src: art('Horizonte', '#3f5058', '#b18a72', '#fde4b2'), isPublic: true }
  ]},
  { id: 'eventos', name: 'Eventos', description: 'A energia dos momentos que merecem ser lembrados.', cover: true, images: [
    { id: 'ev1', name: 'Palco e emoção', src: art('Palco e emoção', '#101821', '#283f5c', '#efb758'), isPublic: true },
    { id: 'ev2', name: 'Encontro', src: art('Encontro', '#211a18', '#735341', '#ffc87c'), isPublic: true }
  ]},
  { id: 'astrofotografia', name: 'Astrofotografia', description: 'O céu profundo em paisagens extraordinárias.', cover: true, images: [
    { id: 'a1', name: 'Via Láctea', src: art('Via Láctea', '#060b1a', '#243157', '#d4e0ff'), isPublic: true },
    { id: 'a2', name: 'Noite estrelada', src: art('Noite estrelada', '#070912', '#392e62', '#aab9ff'), isPublic: true },
    { id: 'a3', name: 'Lua no horizonte', src: art('Lua no horizonte', '#0c1425', '#5b5267', '#fff1c7'), isPublic: true }
  ]},
  { id: 'pagina-inicial', name: 'Página inicial', description: 'Imagens principais e destaques do site.', cover: false, images: [] },
  { id: 'portfolio', name: 'Portfólio', description: 'Curadoria geral do portfólio.', cover: false, images: [] }
];

export const PUBLIC_LIMIT = 5;
export const STORAGE_KEY = 'toposig-galleries-v1';

export function getStoredGalleries() {
  try {
    const value = localStorage.getItem(STORAGE_KEY);
    return value ? JSON.parse(value) : initialGalleries;
  } catch { return initialGalleries; }
}

export function canMakePublic(images, imageId) {
  const current = images.find((image) => image.id === imageId);
  return current?.isPublic || images.filter((image) => image.isPublic).length < PUBLIC_LIMIT;
}
