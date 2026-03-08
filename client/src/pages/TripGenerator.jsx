import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Sparkles, MapPin, Calendar, DollarSign, Loader2, ArrowLeft } from 'lucide-react';
import api from '../api';

/**
 * TripGenerator page: Form to create a new AI-powered trip.
 * Collects destination, days, and budget, then calls the backend
 * which invokes the AI planner and saves the trip to MongoDB.
 * 
 * Data Flow:
 *   Form submit -> api.post('/api/trips', { destination, days, budget })
 *   -> Backend AiTravelPlannerService -> AI API -> Trip saved -> redirect to /trip/:id
 */
function TripGenerator() {
  const [destination, setDestination] = useState('');
  const [days, setDays] = useState('');
  const [budget, setBudget] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const loadingMessages = [
    'Consulting AI Architect...',
    'Crafting your perfect itinerary...',
    'Analyzing destinations & costs...',
    'Building your dream trip...',
  ];
  const [loadingMessage, setLoadingMessage] = useState(loadingMessages[0]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    // Cycle through loading messages for a polished feel
    let msgIndex = 0;
    const interval = setInterval(() => {
      msgIndex = (msgIndex + 1) % loadingMessages.length;
      setLoadingMessage(loadingMessages[msgIndex]);
    }, 2500);

    try {
      const response = await api.post('/api/trips', {
        destination,
        days: parseInt(days),
        budget: parseFloat(budget),
      });

      clearInterval(interval);
      // Navigate to the newly created trip's view
      navigate(`/trip/${response.data.id}`);
    } catch (err) {
      clearInterval(interval);
      const message = err.response?.data?.error || 'Failed to generate trip. Please try again.';
      setError(message);
      setLoading(false);
    }
  };

  return (
    <div className="flex-1 bg-slate-900">
      <div className="max-w-2xl mx-auto px-4 sm:px-6 py-8">
        {/* Back button */}
        <button
          onClick={() => navigate('/dashboard')}
          className="flex items-center gap-2 text-slate-400 hover:text-white transition-colors mb-6"
        >
          <ArrowLeft className="w-4 h-4" />
          Back to Dashboard
        </button>

        {/* Header */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-gradient-to-br from-indigo-500 to-emerald-500 mb-4 shadow-lg shadow-indigo-500/25">
            <Sparkles className="w-8 h-8 text-white" />
          </div>
          <h1 className="text-3xl font-bold text-white">Create New Trip</h1>
          <p className="text-slate-400 mt-2">
            Tell us where you want to go, and our AI will craft the perfect itinerary.
          </p>
        </div>

        {/* Loading overlay */}
        {loading && (
          <div className="bg-slate-800/80 backdrop-blur-xl border border-indigo-500/30 rounded-2xl p-12 text-center shadow-2xl shadow-indigo-500/10">
            <div className="relative inline-flex items-center justify-center mb-6">
              <div className="w-20 h-20 rounded-full border-4 border-indigo-500/20 border-t-indigo-500 animate-spin" />
              <Sparkles className="w-8 h-8 text-indigo-400 absolute animate-pulse" />
            </div>
            <h2 className="text-xl font-semibold text-white mb-2">{loadingMessage}</h2>
            <p className="text-slate-400 text-sm">This may take 15-30 seconds depending on the AI response time.</p>
            <div className="mt-6 flex justify-center gap-1">
              {[...Array(3)].map((_, i) => (
                <div
                  key={i}
                  className="w-2 h-2 rounded-full bg-indigo-500 animate-bounce"
                  style={{ animationDelay: `${i * 0.15}s` }}
                />
              ))}
            </div>
          </div>
        )}

        {/* Form */}
        {!loading && (
          <div className="bg-slate-800/50 border border-slate-700/50 rounded-2xl p-8 shadow-xl">
            {error && (
              <div className="bg-rose-500/10 border border-rose-500/30 text-rose-400 px-4 py-3 rounded-xl mb-6 text-sm">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-6">
              <div>
                <label className="flex items-center gap-2 text-sm font-medium text-slate-300 mb-2">
                  <MapPin className="w-4 h-4 text-indigo-400" />
                  Destination
                </label>
                <input
                  type="text"
                  value={destination}
                  onChange={(e) => setDestination(e.target.value)}
                  className="w-full px-4 py-3 bg-slate-900/50 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-all"
                  placeholder="e.g., Tokyo, Japan"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="flex items-center gap-2 text-sm font-medium text-slate-300 mb-2">
                    <Calendar className="w-4 h-4 text-emerald-400" />
                    Number of Days
                  </label>
                  <input
                    type="number"
                    value={days}
                    onChange={(e) => setDays(e.target.value)}
                    className="w-full px-4 py-3 bg-slate-900/50 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-all"
                    placeholder="e.g., 5"
                    min="1"
                    max="30"
                    required
                  />
                </div>
                <div>
                  <label className="flex items-center gap-2 text-sm font-medium text-slate-300 mb-2">
                    <DollarSign className="w-4 h-4 text-amber-400" />
                    Total Budget (USD)
                  </label>
                  <input
                    type="number"
                    value={budget}
                    onChange={(e) => setBudget(e.target.value)}
                    className="w-full px-4 py-3 bg-slate-900/50 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-all"
                    placeholder="e.g., 1500"
                    min="50"
                    step="10"
                    required
                  />
                </div>
              </div>

              <button
                type="submit"
                className="w-full py-3.5 rounded-xl text-white font-semibold bg-gradient-to-r from-indigo-500 to-emerald-500 hover:from-indigo-400 hover:to-emerald-400 shadow-lg shadow-indigo-500/25 hover:shadow-indigo-500/40 transition-all duration-300 flex items-center justify-center gap-2 text-lg"
              >
                <Sparkles className="w-5 h-5" />
                Generate AI Itinerary
              </button>
            </form>
          </div>
        )}
      </div>
    </div>
  );
}

export default TripGenerator;
