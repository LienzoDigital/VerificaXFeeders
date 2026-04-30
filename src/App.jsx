import React, { useState, useEffect, useRef } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { 
  Plus, Play, Save, History, ChevronLeft, MapPin, 
  Trash2, Share2, RefreshCw, CheckCircle, AlertCircle, Signal
} from 'lucide-react';
import { MapContainer, TileLayer, Marker, Popup, Polyline, Circle, useMap } from 'react-leaflet';
import L from 'leaflet';

// Fix for default marker icons in Leaflet with React
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';

let DefaultIcon = L.icon({
    iconUrl: markerIcon,
    shadowUrl: markerShadow,
    iconSize: [25, 41],
    iconAnchor: [12, 41]
});
L.Marker.prototype.options.icon = DefaultIcon;

// --- UTILS ---
const calculateBearing = (lat1, lon1, lat2, lon2) => {
  const dLon = (lon2 - lon1) * Math.PI / 180;
  const y = Math.sin(dLon) * Math.cos(lat2 * Math.PI / 180);
  const x = Math.cos(lat1 * Math.PI / 180) * Math.sin(lat2 * Math.PI / 180) -
            Math.sin(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) * Math.cos(dLon);
  let brng = Math.atan2(y, x) * 180 / Math.PI;
  return (brng + 360) % 360;
};

const getPCIColor = (pci) => {
  const colors = ['#00f2ff', '#7000ff', '#ff00c8', '#ffea00', '#00ff88', '#ff3366', '#ffffff'];
  return colors[pci % colors.length];
};

// Component to update map center
function MapUpdater({ center }) {
  const map = useMap();
  useEffect(() => {
    // Forzar redibujado al montar y cuando cambia el centro
    setTimeout(() => {
      map.invalidateSize();
    }, 250);
    
    if (center && Array.isArray(center) && Number.isFinite(center[0]) && Number.isFinite(center[1])) {
      map.setView(center, map.getZoom());
    }
  }, [center, map]);
  return null;
}

// --- MAIN APP ---
export default function App() {
  const [screen, setScreen] = useState('splash');
  const [siteData, setSiteData] = useState(() => {
    try {
      const saved = localStorage.getItem('siteData');
      if (saved) {
        const parsed = JSON.parse(saved);
        // Validar que lat y lng sean números reales
        return {
          cellId: parsed.cellId || '',
          lat: Number.isFinite(parseFloat(parsed.lat)) ? parseFloat(parsed.lat) : -34.6037,
          lng: Number.isFinite(parseFloat(parsed.lng)) ? parseFloat(parsed.lng) : -58.3816,
          sectors: parseInt(parsed.sectors) || 3,
          azimuths: Array.isArray(parsed.azimuths) ? parsed.azimuths : [0, 120, 240],
          pcis: Array.isArray(parsed.pcis) ? parsed.pcis : [1, 2, 3]
        };
      }
    } catch (e) { console.error("Error loading siteData", e); }
    return {
      cellId: '', lat: -34.6037, lng: -58.3816, sectors: 3, 
      azimuths: [0, 120, 240], pcis: [1, 2, 3]
    };
  });
  const [measurements, setMeasurements] = useState(() => {
    const saved = localStorage.getItem('savedMeasurements');
    return saved ? JSON.parse(saved) : [];
  });
  
  const [isMeasuring, setIsMeasuring] = useState(false);
  const [currentPath, setCurrentPath] = useState([]);
  const [resultsMessage, setResultsMessage] = useState(null);

  // Splash timeout
  useEffect(() => {
    const timer = setTimeout(() => setScreen('main'), 2000);
    return () => clearTimeout(timer);
  }, []);

  // Persistence
  useEffect(() => {
    localStorage.setItem('siteData', JSON.stringify(siteData));
  }, [siteData]);

  useEffect(() => {
    localStorage.setItem('savedMeasurements', JSON.stringify(measurements));
  }, [measurements]);

  // Handle Simulation
  useEffect(() => {
    let interval;
    if (isMeasuring) {
      interval = setInterval(() => {
        // Simulate movement and cell data
        const lastPos = currentPath.length > 0 ? currentPath[currentPath.length - 1] : { lat: siteData.lat, lng: siteData.lng };
        const newLat = lastPos.lat + (Math.random() - 0.5) * 0.001;
        const newLng = lastPos.lng + (Math.random() - 0.5) * 0.001;
        
        // Find bearing to see which sector it should be
        const bearing = calculateBearing(siteData.lat, siteData.lng, newLat, newLng);
        
        // Assign a PCI (simulated detection)
        // To simulate error, sometimes we pick a wrong PCI
        let detectedPCI;
        const correctSectorIndex = siteData.azimuths.findIndex(az => {
          let diff = Math.abs(bearing - az);
          if (diff > 180) diff = 360 - diff;
          return diff <= 32.5;
        });

        if (correctSectorIndex !== -1 && Math.random() > 0.1) {
          detectedPCI = siteData.pcis[correctSectorIndex];
        } else {
          detectedPCI = Math.floor(Math.random() * 10) + 1; // Wrong PCI
        }

        setCurrentPath(prev => [...prev, {
          lat: newLat, 
          lng: newLng, 
          pci: detectedPCI, 
          rsrp: -70 - Math.random() * 30,
          timestamp: Date.now()
        }]);
      }, 1000);
    }
    return () => clearInterval(interval);
  }, [isMeasuring, currentPath, siteData]);

  const handleFinish = () => {
    setIsMeasuring(false);
    if (currentPath.length === 0) return;

    // Evaluation Logic
    let passCount = 0;
    currentPath.forEach(point => {
      const bearing = calculateBearing(siteData.lat, siteData.lng, point.lat, point.lng);
      const targetSectorIndex = siteData.azimuths.findIndex(az => {
        let diff = Math.abs(bearing - az);
        if (diff > 180) diff = 360 - diff;
        return diff <= 32.5;
      });

      if (targetSectorIndex !== -1 && point.pci === siteData.pcis[targetSectorIndex]) {
        passCount++;
      }
    });

    const passRate = passCount / currentPath.length;
    const isPass = passRate >= 0.85;

    setResultsMessage({ text: isPass ? "PASS" : "ERROR", type: isPass ? "pass" : "error" });
    
    // Save results
    const newResult = {
      id: Date.now(),
      cellId: siteData.cellId || "Sitiio Desconocido",
      date: new Date().toLocaleString(),
      pass: isPass,
      path: currentPath
    };
    setMeasurements([newResult, ...measurements]);

    setTimeout(() => setResultsMessage(null), 3000);
  };

  const handleReset = () => {
    setCurrentPath([]);
    setIsMeasuring(false);
  };

  // --- VIEWS ---

  if (screen === 'splash') return (
    <div className="h-full flex flex-col items-center justify-center bg-[#050508]">
      <motion.div 
        initial={{ scale: 0.5, opacity: 0 }} 
        animate={{ scale: 1, opacity: 1 }}
        transition={{ duration: 0.8, ease: "easeOut" }}
        className="flex flex-col items-center"
      >
        <div className="w-24 h-24 bg-gradient-to-br from-[#00f2ff] to-[#7000ff] rounded-3xl flex items-center justify-center shadow-[0_0_40px_rgba(0,242,255,0.3)] mb-6">
          <Signal size={48} color="white" />
        </div>
        <h1 className="text-3xl font-bold tracking-tighter text-white">XFEEDER <span className="text-[#00f2ff]">PRO</span></h1>
        <p className="text-gray-500 mt-2 font-light">RF Verification System</p>
      </motion.div>
    </div>
  );

  return (
    <div className="h-full flex flex-col max-w-md mx-auto relative overflow-hidden">
      <AnimatePresence mode="wait">
        {screen === 'main' && (
          <motion.div 
            key="main"
            initial={{ opacity: 0, x: 20 }} 
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: -20 }}
            className="p-6 flex flex-col gap-6 h-full justify-center"
          >
            <div className="mb-8">
              <h2 className="text-4xl font-bold">Bienvenido</h2>
              <p className="text-gray-400">Verificador de antenas y cables</p>
            </div>
            
            <button className="btn-primary" onClick={() => setScreen('config')}>
              <Plus size={20} /> Ingresar datos del sitio
            </button>
            
            <button className="btn-primary" onClick={() => setScreen('measure')}>
              <Play size={20} /> Medir
            </button>
            
            <button className="btn-primary bg-opacity-20 bg-white border border-white/10" onClick={() => setScreen('results')}>
              <History size={20} /> Resultados guardados
            </button>
          </motion.div>
        )}

        {screen === 'config' && (
          <motion.div 
            key="config"
            initial={{ opacity: 0, x: 20 }} 
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: -20 }}
            className="p-6 h-full overflow-y-auto"
          >
            <div className="flex items-center gap-4 mb-8">
              <button onClick={() => setScreen('main')} className="p-2 glass rounded-full">
                <ChevronLeft size={20} />
              </button>
              <h2 className="text-xl font-bold">Datos del Sitio</h2>
            </div>

            <div className="input-group">
              <label>Cell ID (Nombre del Sitio)</label>
              <input 
                value={siteData.cellId} 
                onChange={e => setSiteData({...siteData, cellId: e.target.value})}
                placeholder="Ej: SITE_001_A"
              />
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="input-group">
                <label>Latitud</label>
                <input 
                  type="number" step="any"
                  value={siteData.lat} 
                  onChange={e => {
                    const val = parseFloat(e.target.value);
                    setSiteData({...siteData, lat: isNaN(val) ? 0 : val});
                  }}
                />
              </div>
              <div className="input-group">
                <label>Longitud</label>
                <input 
                  type="number" step="any"
                  value={siteData.lng} 
                  onChange={e => {
                    const val = parseFloat(e.target.value);
                    setSiteData({...siteData, lng: isNaN(val) ? 0 : val});
                  }}
                />
              </div>
            </div>

            {/* Mini Map */}
            <div className="h-60 bg-[#111] rounded-2xl mb-6 overflow-hidden border border-white/10" style={{position: 'relative', zIndex: 1}}>
              {(!isNaN(siteData.lat) && !isNaN(siteData.lng)) ? (
                <MapContainer center={[siteData.lat, siteData.lng]} zoom={15} style={{height: '240px', width: '100%'}} zoomControl={false}>
                  <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
                  <Marker position={[siteData.lat, siteData.lng]} />
                  <MapUpdater center={[siteData.lat, siteData.lng]} />
                </MapContainer>
              ) : (
                <div className="h-full flex items-center justify-center text-gray-500 text-xs">Esperando coordenadas válidas...</div>
              )}
            </div>

            <div className="input-group">
              <label>Sectores</label>
              <input 
                type="number" 
                value={siteData.sectors} 
                onChange={e => {
                  const s = parseInt(e.target.value) || 1;
                  setSiteData({
                    ...siteData, 
                    sectors: s,
                    azimuths: Array(s).fill(0).map((_, i) => siteData.azimuths[i] || 0),
                    pcis: Array(s).fill(0).map((_, i) => siteData.pcis[i] || 0)
                  });
                }}
              />
            </div>

            {[...Array(siteData.sectors)].map((_, i) => (
              <div key={i} className="glass p-4 mb-4 grid grid-cols-2 gap-4">
                <div className="input-group m-0">
                  <label>Azimuth #{i+1}</label>
                  <input 
                    type="number" 
                    value={siteData.azimuths[i]} 
                    onChange={e => {
                      const newAz = [...siteData.azimuths];
                      newAz[i] = parseInt(e.target.value);
                      setSiteData({...siteData, azimuths: newAz});
                    }}
                  />
                </div>
                <div className="input-group m-0">
                  <label>PCI #{i+1}</label>
                  <input 
                    type="number" 
                    value={siteData.pcis[i]} 
                    onChange={e => {
                      const newPcis = [...siteData.pcis];
                      newPcis[i] = parseInt(e.target.value);
                      setSiteData({...siteData, pcis: newPcis});
                    }}
                  />
                </div>
              </div>
            ))}
          </motion.div>
        )}

        {screen === 'measure' && (
          <motion.div 
            key="measure"
            initial={{ opacity: 0 }} 
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="h-full flex flex-col p-4"
          >
            <div className="flex justify-between items-center mb-4">
              <button onClick={() => setScreen('main')} className="p-2 glass rounded-full">
                <ChevronLeft size={20} />
              </button>
              <div className="flex gap-2">
                {!isMeasuring ? (
                  <button className="btn-primary py-2 px-6" onClick={() => setIsMeasuring(true)}>
                    Iniciar
                  </button>
                ) : (
                  <button className="btn-primary py-2 px-6 bg-red-500" onClick={handleFinish}>
                    Finalizar
                  </button>
                )}
              </div>
            </div>

            <div className="w-full bg-[#111] rounded-2xl overflow-hidden relative mb-4 border border-white/10" style={{height: '350px', zIndex: 1}}>
              {(!isNaN(siteData.lat) && !isNaN(siteData.lng)) ? (
                <MapContainer center={[siteData.lat, siteData.lng]} zoom={16} style={{height: '100%', width: '100%'}}>
                  <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
                  <MapUpdater center={[siteData.lat, siteData.lng]} />
                  
                  {/* Antena Reference */}
                  <Marker position={[siteData.lat, siteData.lng]}>
                    <Popup>Antena: {siteData.cellId}</Popup>
                  </Marker>

                  {/* Draw Azimuth Cones (Visual guide) */}
                  {siteData.azimuths.map((az, i) => (
                    <Circle 
                      key={i}
                      center={[siteData.lat, siteData.lng]}
                      radius={100}
                      pathOptions={{ color: getPCIColor(siteData.pcis[i]), fillOpacity: 0.2, dashArray: '5, 10' }}
                    />
                  ))}

                  {/* Measurement Path */}
                  {currentPath.map((point, idx) => (
                    <Circle 
                      key={idx}
                      center={[point.lat, point.lng]}
                      radius={3}
                      pathOptions={{ color: getPCIColor(point.pci), fillColor: getPCIColor(point.pci), fillOpacity: 0.8 }}
                    />
                  ))}
                </MapContainer>
              ) : (
                <div className="h-full flex items-center justify-center text-gray-500">Coordendas de sitio inválidas</div>
              )}

              {isMeasuring && (
                <div className="absolute top-4 right-4 z-[1000] glass p-3 text-xs flex flex-col gap-1">
                  <div className="flex items-center gap-2">
                    <div className="w-2 h-2 rounded-full bg-red-500 animate-pulse" />
                    <span>Capturando...</span>
                  </div>
                  {currentPath.length > 0 && (
                    <>
                      <div>PCI: {currentPath[currentPath.length-1].pci}</div>
                      <div>RSRP: {currentPath[currentPath.length-1].rsrp.toFixed(1)} dBm</div>
                    </>
                  )}
                </div>
              )}
            </div>

            <button className="btn-primary bg-opacity-20 bg-white border border-white/10" onClick={handleReset}>
              <RefreshCw size={18} /> Reiniciar medición
            </button>

            {resultsMessage && (
              <div className={`status-badge ${resultsMessage.type === 'pass' ? 'text-green-400 bg-green-950/80 border border-green-500/50' : 'text-red-400 bg-red-950/80 border border-red-500/50'}`}>
                {resultsMessage.text}
              </div>
            )}
          </motion.div>
        )}

        {screen === 'results' && (
          <motion.div 
            key="results"
            initial={{ opacity: 0, y: 20 }} 
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
            className="p-6 h-full flex flex-col"
          >
            <div className="flex items-center gap-4 mb-8">
              <button onClick={() => setScreen('main')} className="p-2 glass rounded-full">
                <ChevronLeft size={20} />
              </button>
              <h2 className="text-xl font-bold">Mediciones Guardadas</h2>
            </div>

            <div className="flex-grow overflow-y-auto space-y-4">
              {measurements.length === 0 ? (
                <div className="text-center text-gray-500 mt-20">No hay mediciones guardadas</div>
              ) : measurements.map(m => (
                <div key={m.id} className="glass p-4 flex justify-between items-center">
                  <div>
                    <h3 className="font-semibold text-white">{m.cellId}</h3>
                    <p className="text-xs text-gray-400">{m.date}</p>
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded ${m.pass ? 'bg-green-500/20 text-green-400' : 'bg-red-500/20 text-red-400'}`}>
                      {m.pass ? 'PASS' : 'ERROR'}
                    </span>
                  </div>
                  <div className="flex gap-2">
                    <button className="p-2 hover:text-[#00f2ff] transition-colors"><Share2 size={18} /></button>
                    <button 
                      className="p-2 hover:text-red-500 transition-colors"
                      onClick={() => {
                        if(confirm("¿Estás seguro de borrar esta medición?")) {
                          setMeasurements(measurements.filter(item => item.id !== m.id));
                        }
                      }}
                    ><Trash2 size={18} /></button>
                  </div>
                </div>
              ))}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
