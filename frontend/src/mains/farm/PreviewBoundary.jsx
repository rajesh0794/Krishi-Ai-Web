import { Component } from 'react';

export default class PreviewBoundary extends Component {
  constructor(props) {
    super(props);
    this.state = { failed: false };
  }

  static getDerivedStateFromError() {
    return { failed: true };
  }

  componentDidCatch(error) {
    console.error('Could not load the 3D preview:', error);
  }

  render() {
    if (this.state.failed) {
      return (
        <div role="alert" className="rounded-2xl border border-amber-200 bg-amber-50 p-6 text-sm text-amber-950">
          <p className="font-semibold">The 3D preview could not load.</p>
          <p className="mt-2 leading-relaxed">Your map and export options are still available. Save or export your work, then reload this page. If it still fails locally, restart the Vite server.</p>
        </div>
      );
    }
    return this.props.children;
  }
}
