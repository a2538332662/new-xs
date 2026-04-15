import React, { useEffect, useMemo, useState } from 'react';
import { MapContainer, Marker, TileLayer, useMapEvents } from 'react-leaflet';
import L from 'leaflet';

type Props = {
  open: boolean;
  initialAddress?: string;
  onClose: () => void;
  onSelect: (address: { addressText: string; lat: number; lng: number }) => void;
};

const defaultCenter: [number, number] = [31.2304, 121.4737]; // Shanghai

const markerIcon = new L.Icon({
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41],
});

function ClickToSet({ onPick }: { onPick: (lat: number, lng: number) => void }) {
  useMapEvents({
    click(e) {
      onPick(e.latlng.lat, e.latlng.lng);
    },
  });
  return null;
}

async function reverseGeocode(lat: number, lng: number): Promise<string> {
  // Nominatim (OpenStreetMap) reverse geocoding. No API key required.
  const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(
    lat
  )}&lon=${encodeURIComponent(lng)}&accept-language=zh-CN`;
  const res = await fetch(url, {
    headers: {
      // polite UA (Nominatim usage policy)
      'User-Agent': 'ClashCube-Demo/1.0',
    },
  });
  if (!res.ok) throw new Error(`reverse geocode failed: ${res.status}`);
  const json: any = await res.json();
  const name = json?.display_name?.toString?.();
  if (name) return name;
  return `${lat.toFixed(6)}, ${lng.toFixed(6)}`;
}

export default function AddressPickerModal({ open, onClose, onSelect }: Props) {
  const [pos, setPos] = useState<{ lat: number; lng: number } | null>(null);
  const [loading, setLoading] = useState(false);
  const [addr, setAddr] = useState<string>('');
  const [err, setErr] = useState<string | null>(null);

  const center = useMemo<[number, number]>(() => {
    return pos ? [pos.lat, pos.lng] : defaultCenter;
  }, [pos]);

  useEffect(() => {
    if (!open) return;
    if (pos) return;
    if (!navigator.geolocation) return;

    let cancelled = false;
    setLoading(true);
    navigator.geolocation.getCurrentPosition(
      async (p) => {
        if (cancelled) return;
        const lat = p.coords.latitude;
        const lng = p.coords.longitude;
        setPos({ lat, lng });
        try {
          const text = await reverseGeocode(lat, lng);
          if (!cancelled) setAddr(text);
        } catch {
          // ignore, user can still click on map / type manually
        } finally {
          if (!cancelled) setLoading(false);
        }
      },
      () => {
        if (!cancelled) setLoading(false);
      },
      { enableHighAccuracy: true, timeout: 8000, maximumAge: 60_000 }
    );

    return () => {
      cancelled = true;
    };
  }, [open, pos]);

  if (!open) return null;

  const confirm = async () => {
    if (!pos) {
      setErr('请先在地图上点击选择位置。');
      return;
    }
    setLoading(true);
    setErr(null);
    try {
      const addressText = addr?.trim() || (await reverseGeocode(pos.lat, pos.lng));
      onSelect({ addressText, lat: pos.lat, lng: pos.lng });
      onClose();
    } catch (e: any) {
      setErr(e?.message || '获取地址失败，请重试或手动输入。');
    } finally {
      setLoading(false);
    }
  };

  const pick = async (lat: number, lng: number) => {
    setPos({ lat, lng });
    setLoading(true);
    setErr(null);
    try {
      const text = await reverseGeocode(lat, lng);
      setAddr(text);
    } catch {
      setAddr('');
      setErr('无法自动解析地址，可继续选择或手动填写。');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-100">
      <div className="absolute inset-0 bg-black/70" onClick={onClose} />
      <div className="absolute left-1/2 top-1/2 w-[min(900px,calc(100vw-24px))] -translate-x-1/2 -translate-y-1/2 rounded-3xl bg-[#111] border border-white/10 overflow-hidden shadow-2xl">
        <div className="px-6 py-4 border-b border-white/10 flex items-center justify-between">
          <div className="font-bold text-white">在地图上选择地址</div>
          <button type="button" onClick={onClose} className="text-sm text-white/70 hover:text-white">
            关闭
          </button>
        </div>

        <div className="grid md:grid-cols-[1fr,360px] gap-0">
          <div className="h-[420px] md:h-[520px]">
            <MapContainer center={center} zoom={12} style={{ height: '100%', width: '100%' }}>
              <TileLayer
                attribution="&copy; OpenStreetMap contributors"
                url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
              />
              <ClickToSet onPick={pick} />
              {pos && <Marker position={[pos.lat, pos.lng]} icon={markerIcon} />}
            </MapContainer>
          </div>

          <div className="p-6 space-y-4">
            <div className="text-sm text-white/70">
              点击地图选择位置，系统会尝试自动填充地址；你也可以在下方手动修改。
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#b3b3b3] mb-2">详细地址</label>
              <textarea
                value={addr}
                onChange={(e) => setAddr(e.target.value)}
                rows={4}
                className="w-full bg-black border border-white/10 rounded-xl px-4 py-3 text-white focus:outline-none focus:border-[#00c6ff] transition-colors resize-none"
                placeholder="省/市/区/街道/门牌号"
              />
            </div>

            {err && (
              <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">
                {err}
              </div>
            )}

            <button
              type="button"
              disabled={loading}
              onClick={confirm}
              className="w-full py-3 rounded-full bg-[#00c6ff] text-black font-bold hover:bg-[#00b0e6] transition-colors disabled:opacity-60"
            >
              {loading ? '处理中…' : '确认使用该地址'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

