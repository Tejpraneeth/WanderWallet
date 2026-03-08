import { useState } from 'react';
import { TrainFront, MapPin, Clock, DollarSign, Loader2, ArrowRight, Search } from 'lucide-react';
import api from '../api';

/**
 * TransitAdvisor: Standalone widget for getting AI-generated
 * transit options between two locations.
 * 
 * Data Flow:
 *   Form (origin, destination) -> api.get('/api/transit?origin=X&destination=Y')
 *   -> Backend AiTransitAdvisorService -> AI API -> TransitOption[] -> Card display
 */
function TransitAdvisor() {
  const [origin, setOrigin] = useState('');
  const [destination, setDestination] = useState('');
  const [options, setOptions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [searched, setSearched] = useState(false);

  // Maps transport modes to icon colors and background styles
  const getModeStyle = (mode) => {
    const modeLower = (mode || '').toLowerCase();
    if (modeLower.includes('train') || modeLower.includes('rail') || modeLower.includes('metro'))
      return { color: 'text-indigo-400', bg: 'bg-indigo-500/10', border: 'border-indigo-500/20' };
    if (modeLower.includes('bus') || modeLower.includes('coach'))
      return { color: 'text-emerald-400', bg: 'bg-emerald-500/10', border: 'border-emerald-500/20' };
    if (modeLower.includes('flight') || modeLower.includes('air') || modeLower.includes('plane'))
      return { color: 'text-sky-400', bg: 'bg-sky-500/10', border: 'border-sky-500/20' };
    if (modeLower.includes('taxi') || modeLower.includes('ride') || modeLower.includes('uber') || modeLower.includes('cab'))
      return { color: 'text-amber-400', bg: 'bg-amber-500/10', border: 'border-amber-500/20' };
    if (modeLower.includes('ferry') || modeLower.includes('boat') || modeLower.includes('ship'))
      return { color: 'text-cyan-400', bg: 'bg-cyan-500/10', border: 'border-cyan-500/20' };
    return { color: 'text-purple-400', bg: 'bg-purple-500/10', border: 'border-purple-500/20' };
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    setSearched(true);
    setOptions([]);

    try {
      const response = await api.get('/api/transit', {
        params: { origin, destination },
      });
      setOptions(response.data);
    } catch (err) {
      const message = err.response?.data?.error || 'Failed to fetch transit options. Please try again.';
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex-1 bg-slate-900">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 py-8">
        {/* Header */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-gradient-to-br from-indigo-500 to-cyan-500 mb-4 shadow-lg shadow-indigo-500/25">
            <TrainFront className="w-8 h-8 text-white" />
          </div>
          <h1 className="text-3xl font-bold text-white">Transit Advisor</h1>
          <p className="text-slate-400 mt-2">
            Get AI-powered transit recommendations between any two locations.
          </p>
        </div>

        {/* Search Form */}
        <div className="bg-slate-800/50 border border-slate-700/50 rounded-2xl p-6 mb-8">
          <form onSubmit={handleSubmit} className="flex flex-col sm:flex-row items-end gap-4">
            <div className="flex-1 w-full">
              <label className="flex items-center gap-2 text-sm font-medium text-slate-300 mb-2">
                <MapPin className="w-4 h-4 text-emerald-400" />
                Origin
              </label>
              <input
                type="text"
                value={origin}
                onChange={(e) => setOrigin(e.target.value)}
                className="w-full px-4 py-3 bg-slate-900/50 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-all"
                placeholder="e.g., New York"
                required
              />
            </div>

            {/* Arrow separator */}
            <div className="hidden sm:flex items-center justify-center w-10 h-10 rounded-full bg-slate-700/50 mb-0.5 flex-shrink-0">
              <ArrowRight className="w-5 h-5 text-slate-400" />
            </div>

            <div className="flex-1 w-full">
              <label className="flex items-center gap-2 text-sm font-medium text-slate-300 mb-2">
                <MapPin className="w-4 h-4 text-rose-400" />
                Destination
              </label>
              <input
                type="text"
                value={destination}
                onChange={(e) => setDestination(e.target.value)}
                className="w-full px-4 py-3 bg-slate-900/50 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-all"
                placeholder="e.g., Washington D.C."
                required
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="px-6 py-3 rounded-xl bg-gradient-to-r from-indigo-500 to-indigo-600 text-white font-semibold hover:from-indigo-400 hover:to-indigo-500 shadow-lg shadow-indigo-500/25 disabled:opacity-50 disabled:cursor-not-allowed transition-all duration-300 flex items-center gap-2 flex-shrink-0"
            >
              {loading ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : (
                <Search className="w-5 h-5" />
              )}
              {loading ? 'Searching...' : 'Search'}
            </button>
          </form>
        </div>

        {/* Error */}
        {error && (
          <div className="bg-rose-500/10 border border-rose-500/30 text-rose-400 px-4 py-3 rounded-xl mb-6 text-sm">
            {error}
          </div>
        )}

        {/* Loading */}
        {loading && (
          <div className="text-center py-12">
            <Loader2 className="w-10 h-10 text-indigo-500 animate-spin mx-auto mb-4" />
            <p className="text-slate-400">Analyzing transit routes with AI...</p>
          </div>
        )}

        {/* Results */}
        {!loading && options.length > 0 && (
          <div className="space-y-4">
            <h2 className="text-lg font-semibold text-white mb-4">
              Transit Options: {origin} → {destination}
            </h2>
            {options.map((option, index) => {
              const style = getModeStyle(option.mode);
              return (
                <div
                  key={index}
                  className={`bg-slate-800/50 border ${style.border} rounded-2xl p-5 hover:bg-slate-800/80 transition-all duration-200 flex flex-col sm:flex-row items-start sm:items-center gap-4`}
                >
                  {/* Mode badge */}
                  <div className={`${style.bg} rounded-xl px-4 py-3 text-center min-w-[100px]`}>
                    <TrainFront className={`w-6 h-6 ${style.color} mx-auto mb-1`} />
                    <p className={`text-sm font-semibold ${style.color}`}>{option.mode}</p>
                  </div>

                  {/* Details */}
                  <div className="flex-1">
                    <p className="text-sm text-slate-200 mb-2">{option.description}</p>
                    <div className="flex flex-wrap items-center gap-4 text-sm text-slate-400">
                      <span className="flex items-center gap-1.5">
                        <Clock className="w-4 h-4" />
                        {option.estimatedTime}
                      </span>
                      <span className="flex items-center gap-1.5">
                        <DollarSign className="w-4 h-4" />
                        ~${option.averageCost}
                      </span>
                    </div>
                  </div>

                  {/* Cost highlight */}
                  <div className="text-right flex-shrink-0">
                    <p className="text-2xl font-bold text-white">${option.averageCost}</p>
                    <p className="text-xs text-slate-500">avg. cost</p>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* No results */}
        {!loading && searched && options.length === 0 && !error && (
          <div className="text-center py-12">
            <p className="text-slate-400">No transit options found. Try different locations.</p>
          </div>
        )}
      </div>
    </div>
  );
}

export default TransitAdvisor;
