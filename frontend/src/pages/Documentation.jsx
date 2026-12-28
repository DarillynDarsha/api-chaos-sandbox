import {
  BookOpen,
  Rocket,
  Box,
  Terminal,
  Zap,
  FileCheck2,
  History,
  Activity,
  ShieldCheck,
  ArrowUpRight,
  ChevronRight,
  Code2,
  CircleHelp,
} from 'lucide-react'

import './Documentation.css'

const sections = [
  {
    id: 'getting-started',
    number: '01',
    title: 'Getting Started',
    description: 'Understand the platform and get started with API testing.',
    icon: Rocket,
    tag: 'BASICS',
    content: [
      {
        heading: 'What is ChaosLab?',
        text: 'ChaosLab is an API Contract & Chaos Sandbox platform designed to test API behaviour, simulate failures, validate response contracts and monitor API resilience.',
      },
      {
        heading: 'How to get started',
        text: 'Create an account, sign in and open the Sandboxes section. Configure a target API environment before sending requests through the API Console.',
      },
    ],
  },
  {
    id: 'sandboxes',
    number: '02',
    title: 'Sandbox Management',
    description: 'Configure and manage isolated API testing environments.',
    icon: Box,
    tag: 'WORKSPACE',
    content: [
      {
        heading: 'Create a sandbox',
        text: 'Open Sandboxes and create a new environment by providing a name and target API base URL.',
      },
      {
        heading: 'Configure sandbox behaviour',
        text: 'Enable or disable a sandbox and configure supported latency, failure-rate and timeout simulation settings.',
      },
    ],
  },
  {
    id: 'api-console',
    number: '03',
    title: 'API Console',
    description: 'Send requests and inspect API responses.',
    icon: Terminal,
    tag: 'REQUESTS',
    content: [
      {
        heading: 'Send API requests',
        text: 'Choose a sandbox, select an HTTP method and enter the request path. Supported methods include GET, POST, PUT, PATCH and DELETE.',
      },
      {
        heading: 'Inspect responses',
        text: 'Review the response status, response body and request performance after executing an API request.',
      },
    ],
  },
  {
    id: 'chaos-simulation',
    number: '04',
    title: 'Chaos Simulation',
    description: 'Test how APIs behave under simulated failure conditions.',
    icon: Zap,
    tag: 'RESILIENCE',
    content: [
      {
        heading: 'Latency simulation',
        text: 'Configure artificial response delays to understand how your application behaves when an API responds slowly.',
      },
      {
        heading: 'Failure simulation',
        text: 'Configure a failure rate to simulate unsuccessful API requests and observe how your application handles errors.',
      },
      {
        heading: 'Timeout simulation',
        text: 'Use timeout settings to test API behaviour under delayed or unavailable response conditions.',
      },
    ],
  },
  {
    id: 'contracts',
    number: '05',
    title: 'API Contracts',
    description: 'Validate API responses against defined expectations.',
    icon: FileCheck2,
    tag: 'VALIDATION',
    content: [
      {
        heading: 'Create a contract',
        text: 'Define the request method, endpoint path, expected response status and response schema for an API endpoint.',
      },
      {
        heading: 'Validate responses',
        text: 'Execute contract validation to check whether the API response matches the configured expectations.',
      },
    ],
  },
  {
    id: 'regression',
    number: '06',
    title: 'Regression Testing',
    description: 'Track contract validation results across multiple runs.',
    icon: History,
    tag: 'TESTING',
    content: [
      {
        heading: 'Run regression tests',
        text: 'Use Validate All to execute enabled contracts for a sandbox and review the overall validation result.',
      },
      {
        heading: 'Review test history',
        text: 'Open Regression History to inspect previous test runs and their individual validation results.',
      },
    ],
  },
  {
    id: 'traffic',
    number: '07',
    title: 'Traffic Monitoring',
    description: 'Observe API requests and their outcomes.',
    icon: Activity,
    tag: 'MONITORING',
    content: [
      {
        heading: 'Monitor requests',
        text: 'Review recorded API traffic, HTTP methods, request paths, response statuses and latency values.',
      },
      {
        heading: 'Live traffic updates',
        text: 'The Traffic Monitor uses the application traffic stream to receive real-time request updates.',
      },
    ],
  },
  {
    id: 'analytics',
    number: '08',
    title: 'Resilience Analytics',
    description: 'Understand API performance and reliability.',
    icon: ShieldCheck,
    tag: 'ANALYTICS',
    content: [
      {
        heading: 'Performance metrics',
        text: 'Review request totals, successful and failed requests, average latency and reliability indicators.',
      },
      {
        heading: 'Resilience reports',
        text: 'Use the Resilience Report to review sandbox performance and identify potential reliability weaknesses.',
      },
    ],
  },
]

function Documentation() {
  const scrollToSection = (id) => {
    document.getElementById(id)?.scrollIntoView({
      behavior: 'smooth',
      block: 'start',
    })
  }

  return (
    <div className="documentation-page">

      {/* HEADER */}

      <section className="documentation-heading">

        <div>
          <div className="documentation-eyebrow">
            <span />
            DEVELOPER RESOURCES
          </div>

          <h1>Documentation</h1>

          <p>
            Everything you need to understand, configure and test APIs
            with ChaosLab.
          </p>
        </div>

        <div className="documentation-heading-icon">
          <BookOpen size={29} />
        </div>

      </section>


      {/* HERO */}

      <section className="documentation-hero">

        <div className="documentation-hero-content">

          <span className="documentation-hero-label">
            <Code2 size={13} />
            CHAOSLAB DEVELOPER GUIDE
          </span>

          <h2>Build resilient APIs.<br />Test beyond the happy path.</h2>

          <p>
            Learn how to configure sandbox environments, simulate failures,
            validate API contracts and monitor application resilience.
          </p>

          <button
            onClick={() => scrollToSection('getting-started')}
            className="documentation-start-button"
          >
            Explore the guide
            <ArrowUpRight size={16} />
          </button>

        </div>

        <div className="documentation-hero-visual">
          <div className="documentation-code-card">

            <div className="documentation-code-top">
              <span />
              <span />
              <span />
              <small>API REQUEST</small>
            </div>

            <div className="documentation-code-body">
              <div><span>01</span> <b>POST</b> <i>/api/sandboxes</i></div>
              <div><span>02</span> {'{'}</div>
              <div><span>03</span> &nbsp;&nbsp;<em>"name"</em>: "My Sandbox",</div>
              <div><span>04</span> &nbsp;&nbsp;<em>"enabled"</em>: true</div>
              <div><span>05</span> {'}'}</div>
            </div>

            <div className="documentation-code-status">
              <ShieldCheck size={15} />
              <span>Ready to test</span>
              <i />
            </div>

          </div>
        </div>

      </section>


      {/* GUIDE CONTENT */}

      <section className="documentation-content">

        <div className="documentation-content-heading">
          <div>
            <span className="documentation-section-label">
              LEARNING PATH
            </span>
            <h2>Explore the documentation</h2>
            <p>Choose a topic to learn more about the platform.</p>
          </div>

          <span className="documentation-count">
            {sections.length} GUIDES
          </span>
        </div>


        {/* QUICK NAVIGATION */}

        <div className="documentation-guide-grid">

          {sections.map(({ id, number, title, description, icon: Icon, tag }) => (
            <button
              type="button"
              key={id}
              className="documentation-guide-card"
              onClick={() => scrollToSection(id)}
            >
              <div className="documentation-guide-top">
                <div className="documentation-guide-icon">
                  <Icon size={19} />
                </div>

                <span>{number}</span>
              </div>

              <div className="documentation-guide-info">
                <span className="documentation-guide-tag">{tag}</span>
                <h3>{title}</h3>
                <p>{description}</p>
              </div>

              <div className="documentation-guide-link">
                Read guide <ChevronRight size={15} />
              </div>
            </button>
          ))}

        </div>

      </section>


      {/* DETAILED DOCUMENTATION */}

      <section className="documentation-details">

        <div className="documentation-content-heading">
          <div>
            <span className="documentation-section-label">
              REFERENCE
            </span>
            <h2>Platform guides</h2>
            <p>Step-by-step information about ChaosLab features.</p>
          </div>
        </div>


        {sections.map(({ id, number, title, icon: Icon, content }) => (
          <article
            className="documentation-detail-card"
            id={id}
            key={id}
          >
            <div className="documentation-detail-heading">

              <div className="documentation-detail-icon">
                <Icon size={19} />
              </div>

              <div>
                <span>GUIDE {number}</span>
                <h3>{title}</h3>
              </div>

            </div>

            <div className="documentation-detail-content">

              {content.map((item) => (
                <div className="documentation-detail-item" key={item.heading}>
                  <h4>{item.heading}</h4>
                  <p>{item.text}</p>
                </div>
              ))}

            </div>

          </article>
        ))}

      </section>


      {/* HELP CARD */}

      <section className="documentation-help">

        <div className="documentation-help-icon">
          <CircleHelp size={22} />
        </div>

        <div>
          <h3>Ready to explore ChaosLab?</h3>
          <p>
            Start with a sandbox and explore the platform's API testing
            and resilience features.
          </p>
        </div>

        <span>CHAOSLAB</span>

      </section>


      {/* FOOTER */}

      <footer className="documentation-footer">
        <span>ChaosLab · API Contract & Chaos Sandbox</span>
        <span>Developer Documentation</span>
      </footer>

    </div>
  )
}

export default Documentation
