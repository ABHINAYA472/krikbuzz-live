
import { useEffect, useRef, useState } from 'react';
import {
  Activity, Radio, MessageCircle, BrainCircuit,
  Trophy, Zap, Wifi, Sparkles, Send, LogIn, LogOut
} from 'lucide-react';

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080';

function updateScore(current, ball) {
  if (!current) return current;

  const newCycle = ball.matchCycle !== current.matchCycle;

  const first = newCycle
    ? { runs: 0, wickets: 0, totalBalls: 0, overs: '0.0', runRate: 0 }
    : { ...current.firstInnings };

  const second = newCycle
    ? { runs: 0, wickets: 0, totalBalls: 0, overs: '0.0', runRate: 0 }
    : { ...current.secondInnings };

  const inningsScore = ball.innings === 1 ? first : second;

  inningsScore.runs += ball.runs || 0;
  inningsScore.wickets += ball.wicket ? 1 : 0;

  if (ball.legalDelivery !== false) {
    inningsScore.totalBalls += 1;
  }

  const legalBalls = inningsScore.totalBalls;

  inningsScore.overs =
    `${Math.floor(legalBalls / 6)}.${legalBalls % 6}`;

  inningsScore.runRate = legalBalls > 0
    ? Number((inningsScore.runs * 6 / legalBalls).toFixed(2))
    : 0;

  return {
    ...current,
    matchCycle: ball.matchCycle,
    lastSeq: ball.seq,
    firstInnings: first,
    secondInnings: second,
    innings: ball.innings,
    totalBalls: inningsScore.totalBalls,
    runs: inningsScore.runs,
    wickets: inningsScore.wickets,
    overs: inningsScore.overs,
    runRate: inningsScore.runRate,
    team: ball.innings === 1 ? 'India' : 'Australia'
  };
}

export default function App() {
  const [health, setHealth] = useState('checking');
  const [matches, setMatches] = useState([]);
  const [score, setScore] = useState(null);
  const [balls, setBalls] = useState([]);
  const [commentaries, setCommentaries] = useState([]);
  const [error, setError] = useState('');
  const [wsStatus, setWsStatus] = useState('connecting');

  // Ask Krik
  const [question, setQuestion] = useState('');
  const [chatMessages, setChatMessages] = useState([]);
  const [asking, setAsking] = useState(false);
  const [askError, setAskError] = useState('');

  // Fan Stadium live chat
  const [fanChatMessages, setFanChatMessages] = useState([]);
  const [fanChatText, setFanChatText] = useState('');
  const [fanChatLoading, setFanChatLoading] = useState(true);
  const [sendingFanMessage, setSendingFanMessage] = useState(false);
  const [fanChatError, setFanChatError] = useState('');

  // Fan login
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [signupName, setSignupName] = useState('');
  const [isSignup, setIsSignup] = useState(false);
  const [token, setToken] = useState(
    () => localStorage.getItem('krikbuzz_token') || ''
  );
  const [fanName, setFanName] = useState('');
  const [authError, setAuthError] = useState('');
  const [loggingIn, setLoggingIn] = useState(false);

  // Crowd Predictor
  const [bucket, setBucket] = useState('');
  const [predictionMessage, setPredictionMessage] = useState('');
  const [predictionError, setPredictionError] = useState('');
  const [submittingPrediction, setSubmittingPrediction] = useState(false);
  const [leaderboard, setLeaderboard] = useState([]);

  const lastSeq = useRef(0);
  const scoreCycleRef = useRef(0);

  // Initial API health and matches.
  useEffect(() => {
    Promise.all([
      fetch(`${API}/api/health`).then(r => {
        if (!r.ok) throw new Error('Backend health check failed');
        return r.json();
      }),
      fetch(`${API}/api/matches`).then(r => {
        if (!r.ok) throw new Error('Could not load matches');
        return r.json();
      })
    ])
      .then(([h, m]) => {
        setHealth(h.status);
       setMatches(Array.isArray(m) ? m : (m.matches || []));
      })
      .catch(e => {
        setHealth('offline');
        setError(e.message);
      });
  }, []);

  // WebSocket live feed.
  useEffect(() => {
    let stopped = false;
    let socket = null;
    let reconnectTimer = null;

    const connectWebSocket = (since) => {
      if (stopped) return;

      const WS_API = API.replace(/^http/, 'ws').replace(/\/$/, '');

      socket = new WebSocket(
        `${WS_API}/ws?matchId=demo&since=${since}`
      );

      socket.onopen = () => {
        setWsStatus('connected');
        console.log('KRIKBUZZ WEBSOCKET CONNECTED');
      };

      socket.onmessage = (event) => {
        try {
          const message = JSON.parse(event.data);

          if (message.type === 'commentary') {
            setCommentaries(previous => [
              {
                seq: message.seq,
                commentary: message.commentary,
                id: `${message.seq}-${Date.now()}`
              },
              ...previous
            ].slice(0, 6));

            console.log('AI COMMENTARY:', message.commentary);
            return;
          }

          if (message.type === 'chat') {
            const incomingMessage = {
              id: message.id,
              userId: message.userId,
              userName: message.userName,
              text: message.message,
              createdAt: message.createdAt
            };

            setFanChatMessages(previous => {
              if (previous.some(item => item.id === incomingMessage.id)) {
                return previous;
              }

              return [...previous, incomingMessage].slice(-100);
            });
            return;
          }

          if (message.type !== 'ball') return;
          if (message.seq <= lastSeq.current) return;

          lastSeq.current = message.seq;

          setScore(previous => updateScore(previous, message));

          setBalls(previous => {
            const sameCycle =
              message.matchCycle === scoreCycleRef.current;

            const updatedBalls = sameCycle
              ? [
                  message,
                  ...previous.filter(item => item.seq !== message.seq)
                ]
              : [message];

            scoreCycleRef.current = message.matchCycle;

            return updatedBalls
              .sort((a, b) => b.seq - a.seq)
              .slice(0, 6);
          });

          setError('');

        } catch (e) {
          console.error('Could not process WebSocket message:', e);
        }
      };

      socket.onerror = () => {
        console.log('WebSocket connection error');
      };

      socket.onclose = () => {
        if (!stopped) {
          setWsStatus('reconnecting');

          reconnectTimer = setTimeout(() => {
            connectWebSocket(lastSeq.current);
          }, 2000);
        }
      };
    };

    const loadInitialData = async () => {
      try {
        const response = await fetch(`${API}/api/matches/demo/score`);

        if (!response.ok) {
          throw new Error('Could not load initial score');
        }

        const scoreData = await response.json();

        const ballsResponse = await fetch(
          `${API}/api/matches/demo/balls?since=0`
        );

        if (!ballsResponse.ok) {
          throw new Error('Could not load recent balls');
        }

        const ballsData = await ballsResponse.json();

        if (stopped) return;

        setScore(scoreData);
        scoreCycleRef.current = scoreData.matchCycle;

        const snapshotSeq = scoreData.lastSeq ?? 0;

        const currentCycleBalls = ballsData.balls.filter(
          ball =>
            ball.matchCycle === scoreData.matchCycle &&
            ball.seq <= snapshotSeq
        );

        setBalls(currentCycleBalls.slice(-6).reverse());

        lastSeq.current = snapshotSeq;
        setError('');

        connectWebSocket(lastSeq.current);

      } catch (e) {
        if (!stopped) {
          setError(e.message);
          setWsStatus('reconnecting');
          connectWebSocket(lastSeq.current);
        }
      }
    };

    loadInitialData();

    return () => {
      stopped = true;
      clearTimeout(reconnectTimer);
      if (socket) socket.close();
    };
  }, []);

  // Load the latest Fan Stadium messages.
  useEffect(() => {
    let stopped = false;

    const loadFanChat = async () => {
      try {
        const response = await fetch(`${API}/api/matches/demo/chat`);

        if (!response.ok) {
          throw new Error('Could not load Fan Stadium messages.');
        }

        const data = await response.json();

        if (!stopped) {
          setFanChatMessages(Array.isArray(data) ? data.map(item => ({
            id: item.id,
            userId: item.userId,
            userName: item.userName,
            text: item.message,
            createdAt: item.createdAt
          })) : []);
        }
      } catch (e) {
        if (!stopped) {
          setFanChatError(e.message);
        }
      } finally {
        if (!stopped) {
          setFanChatLoading(false);
        }
      }
    };

    loadFanChat();

    return () => {
      stopped = true;
    };
  }, []);

  // Send a moderated message to Fan Stadium.
  const sendFanMessage = async (event) => {
    event.preventDefault();

    const text = fanChatText.trim();

    if (!token) {
      setFanChatError('Please login before sending a chat message.');
      return;
    }

    if (!text || sendingFanMessage) return;

    setSendingFanMessage(true);
    setFanChatError('');

    try {
      const response = await fetch(`${API}/api/matches/demo/chat`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        },
        body: JSON.stringify({ text })
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(
          data.message || data.error || 'Could not send your message.'
        );
      }

      const savedMessage = {
        id: data.id,
        userName: data.userName || fanName || 'Fan',
        text: data.text || text,
        createdAt: data.createdAt || new Date().toISOString()
      };

      setFanChatMessages(previous => {
        if (previous.some(item => item.id === savedMessage.id)) {
          return previous;
        }

        return [...previous, savedMessage].slice(-100);
      });

      setFanChatText('');
    } catch (e) {
      setFanChatError(e.message);
    } finally {
      setSendingFanMessage(false);
    }
  };

  // Fan login.
  const login = async (event) => {
    event.preventDefault();

    if (!email.trim() || !password) return;

    setLoggingIn(true);
    setAuthError('');

    try {
      const response = await fetch(`${API}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: email.trim(),
          password
        })
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.error || 'Login failed. Check your credentials.');
      }

      localStorage.setItem('krikbuzz_token', data.token);
      setToken(data.token);
      setFanName(data.user?.name || 'Fan');
      setPassword('');
      setAuthError('');

    } catch (e) {
      setAuthError(e.message);
    } finally {
      setLoggingIn(false);
    }
  };

  // Create a new fan account and sign the fan in.
  const signup = async (event) => {
    event.preventDefault();

    if (!signupName.trim() || !email.trim() || !password) return;

    setLoggingIn(true);
    setAuthError('');

    try {
      const response = await fetch(`${API}/api/auth/signup`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          name: signupName.trim(),
          email: email.trim(),
          password
        })
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(
          data.message || data.error || 'Sign up failed. Please check your details.'
        );
      }

      if (!data.token) {
        throw new Error('Account created, but the server did not return a login token. Please log in.');
      }

      localStorage.setItem('krikbuzz_token', data.token);
      setToken(data.token);
      setFanName(data.user?.name || signupName.trim());
      setPassword('');
      setSignupName('');
      setAuthError('');
    } catch (e) {
      setAuthError(e.message);
    } finally {
      setLoggingIn(false);
    }
  };

  const logout = () => {
    localStorage.removeItem('krikbuzz_token');
    setToken('');
    setFanName('');
    setBucket('');
    setPredictionMessage('');
    setPredictionError('');
  };

  // Refresh leaderboard periodically.
  useEffect(() => {
    let stopped = false;

    const loadLeaderboard = async () => {
      try {
        const response = await fetch(
          `${API}/api/matches/demo/leaderboard`
        );

        if (!response.ok) return;

        const data = await response.json();

        if (!stopped) {
          setLeaderboard(Array.isArray(data) ? data : []);
        }
      } catch (e) {
        console.error('Leaderboard could not be loaded:', e);
      }
    };

    loadLeaderboard();
    const timer = setInterval(loadLeaderboard, 5000);

    return () => {
      stopped = true;
      clearInterval(timer);
    };
  }, []);

  // Submit prediction using the latest stored ball.
  const submitPrediction = async (event) => {
    event.preventDefault();

    if (!token) {
      setPredictionError('Please login before submitting a prediction.');
      return;
    }

    if (!bucket || submittingPrediction) return;

    setSubmittingPrediction(true);
    setPredictionMessage('');
    setPredictionError('');

    try {
      const ballsResponse = await fetch(
        `${API}/api/matches/demo/balls`
      );

      if (!ballsResponse.ok) {
        throw new Error('Could not get the latest match balls.');
      }

      const ballsData = await ballsResponse.json();
      const allBalls = ballsData.balls || [];

      if (allBalls.length === 0) {
        throw new Error('The match has not started yet.');
      }

      // The API returns balls in ascending sequence order.
      const latestBall = allBalls[allBalls.length - 1];

      const currentInnings = Number(latestBall.innings);
      const nextOver = Number(latestBall.overNumber) + 1;

      if (nextOver > 20) {
        throw new Error(
          'The next innings has not started yet. Please try again shortly.'
        );
      }

      const response = await fetch(
        `${API}/api/matches/demo/predictions`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`
          },
          body: JSON.stringify({
            innings: currentInnings,
            over: nextOver,
            bucket
          })
        }
      );

      const data = await response.json();

      if (!response.ok) {
        throw new Error(
          data.error || 'Prediction submission failed.'
        );
      }

      setPredictionMessage(
        `Prediction saved! Over ${data.over}: ${data.bucket}`
      );

      setBucket('');

    } catch (e) {
      setPredictionError(e.message);
    } finally {
      setSubmittingPrediction(false);
    }
  };

  // Ask Krik.
  const askKrik = async (event) => {
    event.preventDefault();

    const userQuestion = question.trim();

    if (!userQuestion || asking) return;

    setChatMessages(previous => [
      ...previous,
      { role: 'user', text: userQuestion }
    ]);

    setQuestion('');
    setAsking(true);
    setAskError('');

    try {
      const response = await fetch(`${API}/api/matches/demo/ask`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question: userQuestion })
      });

      if (!response.ok) {
        throw new Error('Could not get an answer. Please try again.');
      }

      const data = await response.json();

      setChatMessages(previous => [
        ...previous,
        { role: 'assistant', text: data.answer }
      ]);

    } catch (e) {
      setAskError(e.message);
    } finally {
      setAsking(false);
    }
  };

  const demo = matches.find(m => m.id === 'demo');

  // balls is sorted newest first.
  const latestBall = balls.length > 0 ? balls[0] : null;

  const upcomingOver = latestBall
    ? Number(latestBall.overNumber) + 1
    : 1;

  const predictionInnings = latestBall
    ? Number(latestBall.innings)
    : score?.innings || 1;

  return (
    <main className="shell">
      <nav className="nav">
        <a className="brand" href="#">
          <span className="brand-mark">K</span> KRIKBUZZ <b>LIVE</b>
        </a>

        <div className="nav-right">
          <span className="live-dot" /> LIVE CENTRE
          <span className="avatar">F</span>
        </div>
      </nav>

      <section className="hero">
        <div className="eyebrow">
          <span className="pulse" /> THE GAME, AS IT HAPPENS
        </div>

        <h1>Every ball.<br /><em>Every moment.</em></h1>

        <p>More than a scorecard. Your seat inside the game.</p>

        <div className="hero-chips">
          <span><Radio size={14}/> Live ball feed</span>
          <span><BrainCircuit size={14}/> AI insights</span>
          <span><Trophy size={14}/> Fan predictions</span>
        </div>
      </section>

      <section className="section-head">
        <div>
          <div className="eyebrow">MATCH CENTRE / 001</div>
          <h2>On the field</h2>
        </div>

        <div className={`connection ${health === 'ok' ? 'good' : 'bad'}`}>
          <Wifi size={14}/>
          {health === 'ok' ? 'API CONNECTED' :
            health === 'checking' ? 'CONNECTING' : 'API OFFLINE'}
        </div>
      </section>

      {error && <div className="error" role="alert">{error}</div>}

      <section className="match-card">
        <div className="match-top">
          <span className="live-label"><i /> LIVE MATCH</span>
          <span className="format">T20 · ALWAYS LIVE</span>
        </div>

        <div className="teams">
          <div className="team">
            <div className="flag india">IND</div>
            <div>
              <strong>{demo?.team1 || 'India'}</strong>
              <small>HOME SIDE</small>
            </div>
          </div>

          <div className="versus">VS</div>

          <div className="team">
            <div className="flag aus">AUS</div>
            <div>
              <strong>{demo?.team2 || 'Australia'}</strong>
              <small>AWAY SIDE</small>
            </div>
          </div>
        </div>

        <div className="score-placeholder">
          <div>
            <strong>
              {score ? `${score.runs}/${score.wickets}` : '--/--'}
            </strong>
            <span>
              {score ? `${score.team} BATTING` : 'Loading live score...'}
            </span>
          </div>

          <div className="overs">
            {score ? score.overs : '0.0'}
            <small>OVERS</small>
          </div>
        </div>

        {score && (
          <div className="match-bottom">
            <span><Activity size={15}/> Run rate: {score.runRate}</span>
            <span>{score.totalBalls} LEGAL BALLS</span>
          </div>
        )}

        <div className="match-bottom">
          <span><Activity size={15}/> {demo?.venue || 'Krikbuzz Demo Stadium'}</span>
          <span className="status">{demo?.status || 'LOADING'}</span>
        </div>
      </section>

      <section className="section-head">
        <div>
          <div className="eyebrow">DELIVERY TRACKER</div>
          <h2>Recent balls</h2>
        </div>

        <span className="format">
          {wsStatus === 'connected'
            ? '● REAL-TIME LIVE'
            : 'CONNECTING TO LIVE FEED...'}
        </span>
      </section>

      <section className="match-card">
        {balls.length === 0 ? (
          <p>Waiting for deliveries...</p>
        ) : (
          balls.map(ball => (
            <div className="match-bottom" key={ball.seq}>
              <span>Over {ball.overNumber}.{ball.ballInOver}</span>
              <strong>
                {ball.wicket
                  ? `WICKET! (${ball.runs} runs)`
                  : `${ball.runs} RUN${ball.runs === 1 ? '' : 'S'}`}
              </strong>
              <span>#{ball.seq}</span>
            </div>
          ))
        )}
      </section>

      {/* AI Commentary */}
      <section className="section-head">
        <div>
          <div className="eyebrow">POWERED BY GEMINI AI</div>
          <h2>AI Commentary</h2>
        </div>
        <span className="format"><Sparkles size={14}/> LIVE AI</span>
      </section>

      <section className="match-card">
        {commentaries.length === 0 ? (
          <p>Waiting for AI commentary...</p>
        ) : (
          commentaries.map(item => (
            <div className="match-bottom" key={item.id}>
              <span>Ball #{item.seq}</span>
              <strong>{item.commentary}</strong>
            </div>
          ))
        )}
      </section>

      {/* Ask Krik */}
      <section className="section-head" id="ask-krik">
        <div>
          <div className="eyebrow">YOUR AI MATCH ASSISTANT</div>
          <h2>Ask Krik</h2>
        </div>
        <span className="format"><Sparkles size={14}/> GEMINI AI</span>
      </section>

      <section className="match-card ask-card">
        <div className="ask-intro">
          <div className="feature-icon purple"><BrainCircuit /></div>
          <div>
            <h3>Ask anything about the match</h3>
            <p>Answers generated using available match data.</p>
          </div>
        </div>

        <div className="chat-messages" aria-live="polite">
          {chatMessages.length === 0 && (
            <div className="chat-empty">
              <MessageCircle size={25}/>
              <p>Welcome to Ask Krik!</p>
              <span>Try asking about the score, wickets or run rate.</span>
            </div>
          )}

          {chatMessages.map((message, index) => (
            <div className={`chat-message ${message.role}`} key={index}>
              <span>{message.role === 'user' ? 'YOU' : 'ASK KRIK'}</span>
              <p>{message.text}</p>
            </div>
          ))}

          {asking && (
            <div className="chat-message assistant">
              <span>ASK KRIK</span>
              <p>Thinking about the match...</p>
            </div>
          )}
        </div>

        {askError && <p className="error" role="alert">{askError}</p>}

        <form className="ask-form" onSubmit={askKrik}>
          <input
            type="text"
            value={question}
            onChange={e => setQuestion(e.target.value)}
            placeholder="Ask about the match..."
            maxLength={500}
            disabled={asking}
            aria-label="Ask Krik a question"
          />
          <button type="submit" disabled={asking || !question.trim()}>
            <Send size={18}/>
          </button>
        </form>

        <div className="ask-hint">
          AI answers are based on the match data available to the assistant.
        </div>
      </section>

      {/* Fan Stadium live chat */}
      <section className="section-head" id="fan-stadium">
        <div>
          <div className="eyebrow">LIVE FAN COMMUNITY</div>
          <h2>Fan Stadium</h2>
        </div>
        <span className="format"><MessageCircle size={14}/> LIVE CHAT</span>
      </section>

      <section className="match-card ask-card">
        <div className="ask-intro">
          <div className="feature-icon blue"><MessageCircle /></div>
          <div>
            <h3>Chat with fellow fans</h3>
            <p>Messages are checked by AI moderation before appearing.</p>
          </div>
        </div>

        <div className="chat-messages" aria-live="polite" aria-relevant="additions">
          {fanChatLoading && <p>Loading fan messages...</p>}

          {!fanChatLoading && fanChatMessages.length === 0 && (
            <div className="chat-empty">
              <MessageCircle size={25}/>
              <p>Welcome to Fan Stadium!</p>
              <span>Be the first to start the match conversation.</span>
            </div>
          )}

          {fanChatMessages.map(message => (
            <div className="chat-message user" key={message.id}>
              <span>{message.userName || 'FAN'}</span>
              <p>{message.text}</p>
            </div>
          ))}
        </div>

        {!token && (
          <p>Please login with your fan account to send messages.</p>
        )}

        {fanChatError && <p className="error" role="alert">{fanChatError}</p>}

        <form className="ask-form" onSubmit={sendFanMessage}>
          <input
            type="text"
            value={fanChatText}
            onChange={event => setFanChatText(event.target.value)}
            placeholder="Share your thoughts on the match..."
            maxLength={500}
            disabled={!token || sendingFanMessage}
            aria-label="Fan Stadium message"
          />
          <button
            type="submit"
            disabled={!token || sendingFanMessage || !fanChatText.trim()}
            aria-label="Send fan chat message"
          >
            <Send size={18}/>
          </button>
        </form>

        <div className="ask-hint">
          Maximum 5 messages per 10 seconds. Abusive messages are blocked.
        </div>
      </section>

      {/* Fan account */}
      <section className="section-head" id="fan-login">
        <div>
          <div className="eyebrow">YOUR FAN ACCOUNT</div>
          <h2>{isSignup ? 'Create Fan Account' : 'Fan Login'}</h2>
        </div>
        <span className="format"><LogIn size={14}/> FAN ACCESS</span>
      </section>

      <section className="match-card">
        {token ? (
          <div>
            <h3>Welcome, {fanName || 'Fan'}!</h3>
            <p>You are logged in and can submit match predictions.</p>
            <button type="button" onClick={logout}>
              <LogOut size={16}/> Logout
            </button>
          </div>
        ) : (
          <form onSubmit={isSignup ? signup : login} className="ask-form">
            {isSignup && (
              <input
                type="text"
                value={signupName}
                onChange={e => setSignupName(e.target.value)}
                placeholder="Your name"
                maxLength={80}
                required
                aria-label="Your name"
              />
            )}
            <input
              type="email"
              value={email}
              onChange={e => setEmail(e.target.value)}
              placeholder="Fan email"
              required
              aria-label="Fan email"
            />
            <input
              type="password"
              value={password}
              onChange={e => setPassword(e.target.value)}
              placeholder="Password (minimum 8 characters)"
              minLength={8}
              required
              aria-label="Fan password"
            />
            <button type="submit" disabled={loggingIn}>
              {loggingIn
                ? (isSignup ? 'Creating account...' : 'Logging in...')
                : (isSignup ? 'Sign Up' : 'Login')}
            </button>
            <button
              type="button"
              onClick={() => {
                setIsSignup(value => !value);
                setAuthError('');
              }}
              disabled={loggingIn}
            >
              {isSignup
                ? 'Already have an account? Login'
                : "Don't have an account? Sign Up"}
            </button>
          </form>
        )}

        {authError && <p className="error" role="alert">{authError}</p>}
      </section>

      {/* Crowd Predictor */}
      <section className="section-head" id="crowd-predictor">
        <div>
          <div className="eyebrow">PREDICT THE NEXT OVER</div>
          <h2>Crowd Predictor</h2>
        </div>
        <span className="format"><Trophy size={14}/> FAN CHALLENGE</span>
      </section>

      <section className="match-card">
        <div className="ask-intro">
          <div className="feature-icon green"><Trophy /></div>
          <div>
            <h3>Predict the runs</h3>
            <p>
              {score
                ? `${score.team} · Innings ${predictionInnings} · Upcoming over ${upcomingOver}`
                : 'Loading match information...'}
            </p>
          </div>
        </div>

        {!token && (
          <p>Please login with your fan account before submitting a prediction.</p>
        )}

        <form onSubmit={submitPrediction}>
          <div className="prediction-options">
            {['0-5', '6-10', '11+'].map(option => (
              <button
                type="button"
                key={option}
                className={bucket === option ? 'prediction-option selected' : 'prediction-option'}
                onClick={() => {
                  setBucket(option);
                  setPredictionMessage('');
                  setPredictionError('');
                }}
                disabled={!token || submittingPrediction}
                aria-pressed={bucket === option}
              >
                {option} runs
              </button>
            ))}
          </div>

          <button
            type="submit"
            disabled={!token || !bucket || submittingPrediction || !score}
          >
            {submittingPrediction ? 'Submitting...' : 'Submit Prediction'}
          </button>
        </form>

        {predictionMessage && (
          <p role="status">{predictionMessage}</p>
        )}

        {predictionError && (
          <p className="error" role="alert">{predictionError}</p>
        )}

        <p className="ask-hint">
          Predictions lock when the over starts. Exact bucket: 10 points.
          Adjacent bucket: 3 points.
        </p>
      </section>

      {/* Leaderboard */}
      <section className="section-head">
        <div>
          <div className="eyebrow">TOP FANS</div>
          <h2>Live Leaderboard</h2>
        </div>
        <span className="format"><Trophy size={14}/> RANKINGS</span>
      </section>

      <section className="match-card">
        {leaderboard.length === 0 ? (
          <p>No leaderboard scores yet. Be the first to predict!</p>
        ) : (
          leaderboard.map(player => (
            <div className="match-bottom" key={player.userId}>
              <span>#{player.rank}</span>
              <strong>{player.name}</strong>
              <span>{player.points} points</span>
            </div>
          ))
        )}
      </section>

      {/* Other features */}
      <section className="feature-grid">
        <article className="feature">
          <div className="feature-icon orange"><Zap/></div>
          <div>
            <h3>Match Pulse</h3>
            <p>Momentum shifts, visualised ball by ball.</p>
            <span>COMING IN PHASE 2</span>
          </div>
        </article>

        <article className="feature">
          <div className="feature-icon purple"><BrainCircuit/></div>
          <div>
            <h3>Ask Krik</h3>
            <p>Ask questions. Get answers grounded in match data.</p>
            <span>NOW AVAILABLE</span>
          </div>
        </article>

        <article className="feature">
          <div className="feature-icon green"><Trophy/></div>
          <div>
            <h3>Crowd Predictor</h3>
            <p>Predict the next over and climb the leaderboard.</p>
            <span>NOW AVAILABLE</span>
          </div>
        </article>

        <article className="feature">
          <div className="feature-icon blue"><MessageCircle/></div>
          <div>
            <h3>Fan Stadium</h3>
            <p>Join the live conversation with fellow fans.</p>
            <span>NOW AVAILABLE</span>
          </div>
        </article>
      </section>

      <footer>
        <span>KRIKBUZZ LIVE © 2026</span>
        <span>BUILT FOR THE LOVE OF CRICKET</span>
      </footer>
    </main>
  );
}
