import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { ArrowLeft, Camera, ChevronLeft, ChevronRight, Eye, EyeOff, ImagePlus, LayoutGrid, Menu, Pencil, Plus, Save, Settings, Trash2, Upload, X } from 'lucide-react';
import { canMakePublic, getStoredGalleries, initialGalleries, PUBLIC_LIMIT, STORAGE_KEY } from './data.js';
import './styles.css';

function useGalleries() {
  const [galleries, setGalleries] = useState(getStoredGalleries);
  useEffect(() => localStorage.setItem(STORAGE_KEY, JSON.stringify(galleries)), [galleries]);
  return [galleries, setGalleries];
}

function Carousel({ gallery }) {
  const images = gallery.images.filter((image) => image.isPublic).slice(0, PUBLIC_LIMIT);
  const [active, setActive] = useState(0);
  useEffect(() => { setActive(0); }, [gallery.id]);
  useEffect(() => {
    if (images.length < 2) return;
    const timer = setInterval(() => setActive((value) => (value + 1) % images.length), 4000);
    return () => clearInterval(timer);
  }, [images.length, gallery.id]);
  if (!images.length) return <div className="portfolio-empty"><Camera size={34}/><span>Aguardando seleção</span></div>;
  return <div className="carousel">
    {images.map((image, index) => <img key={image.id} src={image.src} alt={image.name} className={index === active ? 'active' : ''}/>) }
    {images.length > 1 && <>
      <button className="carousel-control prev" aria-label="Imagem anterior" onClick={() => setActive((active - 1 + images.length) % images.length)}><ChevronLeft/></button>
      <button className="carousel-control next" aria-label="Próxima imagem" onClick={() => setActive((active + 1) % images.length)}><ChevronRight/></button>
      <div className="dots">{images.map((image, index) => <button aria-label={`Mostrar ${image.name}`} key={image.id} className={index === active ? 'active' : ''} onClick={() => setActive(index)}/>)}</div>
    </>}
  </div>;
}

function Home({ galleries }) {
  const portfolio = galleries.filter((gallery) => gallery.cover);
  return <main>
    <header className="site-header"><a className="brand" href="/"><Camera/><span>TOPO<strong>SIG</strong></span></a><nav><a href="#portfolio">Portfólio</a><a href="#sobre">Sobre</a><a className="admin-link" href="/admin/galerias"><Settings size={16}/> Administrar</a></nav><button className="mobile-menu"><Menu/></button></header>
    <section className="hero"><div className="eyebrow">Fotografia autoral</div><h1>Momentos reais.<br/><em>Memórias eternas.</em></h1><p>Transformamos instantes em imagens que atravessam o tempo.</p><a className="primary-button" href="#portfolio">Conheça nosso trabalho <ChevronRight size={18}/></a><div className="scroll-mark">Explore <span/></div></section>
    <section className="portfolio-section" id="portfolio"><div className="section-heading"><div><span className="kicker">Portfólio</span><h2>Histórias em imagens</h2></div><p>Cada galeria é um convite para sentir e reviver momentos únicos.</p></div>
      <div className="portfolio-grid">{portfolio.map((gallery, index) => <article className={`portfolio-card card-${index + 1}`} key={gallery.id}><Carousel gallery={gallery}/><div className="card-overlay"><span>0{index + 1}</span><div><h3>{gallery.name}</h3><p>{gallery.description}</p></div></div></article>)}</div>
    </section>
    <section className="about" id="sobre"><span className="kicker">Nosso olhar</span><h2>Fotografia é presença.</h2><p>Acreditamos em imagens honestas, feitas com cuidado, intenção e sensibilidade.</p></section>
    <footer><a className="brand" href="/"><Camera/><span>TOPO<strong>SIG</strong></span></a><p>© 2026 Toposig Fotografia</p></footer>
  </main>;
}

function GalleryModal({ gallery, onClose, onSave }) {
  const [name, setName] = useState(gallery?.name || '');
  const [description, setDescription] = useState(gallery?.description || '');
  return <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}><form className="modal" onSubmit={(event) => { event.preventDefault(); onSave({ name: name.trim(), description: description.trim() }); }}><button type="button" className="icon-button modal-close" onClick={onClose}><X/></button><span className="kicker">{gallery ? 'Editar galeria' : 'Nova galeria'}</span><h2>{gallery ? 'Informações da galeria' : 'Criar uma galeria'}</h2><label>Nome<input required autoFocus value={name} onChange={(event) => setName(event.target.value)} placeholder="Ex.: Formaturas"/></label><label>Descrição<textarea value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Uma breve descrição..."/></label><div className="modal-actions"><button type="button" className="secondary-button" onClick={onClose}>Cancelar</button><button className="primary-button"><Save size={17}/> Salvar</button></div></form></div>;
}

function Admin({ galleries, setGalleries }) {
  const [selectedId, setSelectedId] = useState(galleries[0]?.id);
  const [modal, setModal] = useState(null);
  const [notice, setNotice] = useState('');
  const selected = galleries.find((gallery) => gallery.id === selectedId) || galleries[0];
  const flash = (message) => { setNotice(message); setTimeout(() => setNotice(''), 3200); };
  const updateSelected = (updater) => setGalleries((all) => all.map((gallery) => gallery.id === selected.id ? updater(gallery) : gallery));
  const upload = (event) => {
    const files = [...event.target.files].filter((file) => file.type.startsWith('image/'));
    files.forEach((file) => { const reader = new FileReader(); reader.onload = () => updateSelected((gallery) => ({ ...gallery, images: [...gallery.images, { id: crypto.randomUUID(), name: file.name.replace(/\.[^.]+$/, ''), src: reader.result, isPublic: false }] })); reader.readAsDataURL(file); });
    if (files.length) flash(`${files.length} ${files.length === 1 ? 'imagem adicionada' : 'imagens adicionadas'}.`);
    event.target.value = '';
  };
  const togglePublic = (id) => updateSelected((gallery) => {
    if (!canMakePublic(gallery.images, id)) { flash(`Você pode selecionar até ${PUBLIC_LIMIT} imagens públicas por galeria.`); return gallery; }
    return { ...gallery, images: gallery.images.map((image) => image.id === id ? { ...image, isPublic: !image.isPublic } : image) };
  });
  const removeImage = (id) => { if (confirm('Excluir esta imagem da galeria?')) updateSelected((gallery) => ({ ...gallery, images: gallery.images.filter((image) => image.id !== id) })); };
  const removeGallery = () => { if (confirm(`Excluir a galeria “${selected.name}” e todas as imagens?`)) { const next = galleries.filter((gallery) => gallery.id !== selected.id); setGalleries(next); setSelectedId(next[0]?.id); } };
  const saveGallery = (values) => {
    if (modal === 'new') { const id = `${values.name.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '-')}-${Date.now()}`; setGalleries([...galleries, { id, ...values, cover: false, images: [] }]); setSelectedId(id); }
    else setGalleries(galleries.map((gallery) => gallery.id === selected.id ? { ...gallery, ...values } : gallery));
    setModal(null);
  };
  if (!selected) return <div className="admin-shell"><button onClick={() => setModal('new')}>Criar primeira galeria</button></div>;
  const publicCount = selected.images.filter((image) => image.isPublic).length;
  return <div className="admin-shell">
    <aside><div className="admin-brand"><a className="brand" href="/"><Camera/><span>TOPO<strong>SIG</strong></span></a><small>PAINEL ADMINISTRATIVO</small></div><div className="sidebar-title"><span>Galerias</span><button title="Nova galeria" onClick={() => setModal('new')}><Plus/></button></div><div className="gallery-list">{galleries.map((gallery) => <button className={gallery.id === selected.id ? 'active' : ''} key={gallery.id} onClick={() => setSelectedId(gallery.id)}><span className="gallery-icon"><LayoutGrid/></span><span><strong>{gallery.name}</strong><small>{gallery.images.length} {gallery.images.length === 1 ? 'arquivo' : 'arquivos'}</small></span><ChevronRight/></button>)}</div><a className="back-site" href="/"><ArrowLeft/> Voltar ao site</a></aside>
    <section className="admin-content"><div className="admin-top"><div><span className="kicker">Gerenciador de conteúdo</span><h1>{selected.name}</h1><p>{selected.description || 'Sem descrição.'}</p></div><div className="top-actions"><button className="secondary-button" onClick={() => setModal('edit')}><Pencil size={17}/> Editar</button><button className="danger-button" onClick={removeGallery}><Trash2 size={17}/> Excluir</button></div></div>
      <div className="admin-toolbar"><div><h2>Arquivos da galeria</h2><p>Selecione até cinco imagens para aparecerem no portfólio público.</p></div><label className="primary-button upload-button"><Upload size={18}/> Adicionar imagens<input type="file" accept="image/*" multiple onChange={upload}/></label></div>
      <div className="selection-status"><span><Eye size={18}/> Seleção pública</span><strong>{publicCount} / {PUBLIC_LIMIT}</strong><div><i style={{width: `${publicCount / PUBLIC_LIMIT * 100}%`}}/></div><small>As imagens selecionadas alternam automaticamente a cada 4 segundos na página inicial.</small></div>
      {selected.images.length ? <div className="image-grid">{selected.images.map((image) => <article className={image.isPublic ? 'image-item public' : 'image-item'} key={image.id}><div className="image-preview"><img src={image.src} alt={image.name}/>{image.isPublic && <span className="public-badge"><Eye size={13}/> No portfólio</span>}<div className="image-actions"><button title={image.isPublic ? 'Remover do portfólio' : 'Exibir no portfólio'} onClick={() => togglePublic(image.id)}>{image.isPublic ? <EyeOff/> : <Eye/>}</button><button title="Excluir imagem" onClick={() => removeImage(image.id)}><Trash2/></button></div></div><div className="image-meta"><input aria-label="Nome da imagem" value={image.name} onChange={(event) => updateSelected((gallery) => ({...gallery, images: gallery.images.map((item) => item.id === image.id ? {...item, name: event.target.value} : item)}))}/><small>{image.isPublic ? 'Visível na página inicial' : 'Somente nesta galeria'}</small></div></article>)}</div> : <div className="empty-state"><ImagePlus/><h3>Nenhuma imagem nesta galeria</h3><p>Adicione arquivos para começar a organizar sua seleção.</p><label className="secondary-button upload-button">Escolher imagens<input type="file" accept="image/*" multiple onChange={upload}/></label></div>}
    </section>{notice && <div className="toast">{notice}</div>}{modal && <GalleryModal gallery={modal === 'edit' ? selected : null} onClose={() => setModal(null)} onSave={saveGallery}/>}</div>;
}

function App() { const [galleries, setGalleries] = useGalleries(); return location.pathname.startsWith('/admin/galerias') ? <Admin galleries={galleries} setGalleries={setGalleries}/> : <Home galleries={galleries}/>; }

createRoot(document.getElementById('root')).render(<App/>);
